package com.github.mauricioaniche.ck;

import com.github.mauricioaniche.ck.metric.MethodInvocationCounter;
import com.github.mauricioaniche.ck.util.MetricsFinder;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InvocationReportTest {
    @TempDir Path dir;

    @Test
    void countsOnlyInsideTheDeclaringMethod() throws IOException {
        Files.writeString(dir.resolve("A.java"), "class A { A(){f(1);} void A(){f(1);} void f(int i){g(); g();} "
                + "int x = g(); {g();} static {g();} static int g(){return 1;} "
                + "void f(String s){g(); class Local {void l(){g();}} f(1);} "
                + "class B {void b(){g();}} }");
        MetricsFinder finder = new MetricsFinder();
        assertFalse(finder.allClassLevelMetrics().stream().anyMatch(MethodInvocationCounter.class::isInstance));
        for (CK ck : List.of(new CK(), new CK(false, 1, false))) {
            Map<String, CKClassResult> results = analyze(ck);
            assertEquals(3, results.size());
            results.values().forEach(result -> assertTrue(result.getMethodInvocations().isEmpty()));
        }
        Map<String, CKClassResult> results = analyze(new CK(false, 1, false, true));
        assertEquals(Map.of("new A/0", Map.of("A.f/1[int]", 1L),
                "A/0", Map.of("A.f/1[int]", 1L),
                "f/1[int]", Map.of("A.g/0", 2L),
                "f/1[java.lang.String]", Map.of("A.g/0", 1L, "A.f/1[int]", 1L)),
                results.get("A").getMethodInvocations());
        assertEquals(Map.of("b/0", Map.of("A.g/0", 1L)), results.get("A$B").getMethodInvocations());
        assertEquals(Map.of("l/0", Map.of("A.g/0", 1L)), results.get("A$1Local").getMethodInvocations());
    }

    private Map<String, CKClassResult> analyze(CK ck) {
        Map<String, CKClassResult> results = new HashMap<>();
        ck.calculate(dir, result -> results.put(result.getClassName(), result));
        return results;
    }

    @Test
    void keepsStandardOutputAndRespectsLiteralDirectories() throws IOException {
        Files.writeString(dir.resolve("Keep.java"), "class Keep { void run(){run();} }");
        for (String name : List.of("true", "false", "--verbose")) {
            Files.writeString(Files.createDirectory(dir.resolve(name)).resolve("Skip.java"), "class Skip {}");
        }
        Path report = dir.resolve("method-invocations.csv");
        Files.writeString(report, "existing");
        String output = dir.toString();
        Runner.main(new String[]{output, "false", "1", "false", output, "true", "false", "--", "--verbose"});
        assertEquals("existing", Files.readString(report));
        String standard = Files.readString(dir.resolve("class.csv"));
        assertFalse(standard.contains("methodInvocations"));
        assertFalse(standard.contains("Skip"));
        Runner.main(new String[]{output, "false", "1", "false", output, "true", "--verbose", "false", "--", "--verbose"});
        assertEquals(standard, Files.readString(dir.resolve("class.csv")));
        assertFalse(Files.exists(dir.resolve("field.csv")));
        assertEquals(2, Files.readAllLines(report).size());
        Files.delete(report);
        Files.createDirectory(report);
        assertThrows(IOException.class, () -> Runner.main(new String[]{output, "false", "1", "false", output, "--verbose"}));
    }

    @Test
    void escapesEachValueAndWritesHeaderForEmptyInput() throws IOException {
        Path file = dir.resolve("report.csv");
        ResultWriter.writeInvocations(file, List.of());
        assertEquals(List.of("file,class,caller,invokedMethod,count"), Files.readAllLines(file));
        String special = "café,\n\"λ\"\r";
        CKClassResult result = new CKClassResult(special, special, "class", 0);
        result.setMethodInvocations(Map.of(special, Map.of(special, Long.MAX_VALUE)));
        ResultWriter.writeInvocations(file, List.of(result));
        List<CSVRecord> rows = org.apache.commons.csv.CSVParser.parse(Files.readString(file), CSVFormat.DEFAULT).getRecords();
        assertEquals(2, rows.size());
        for (int i = 0; i < 4; i++) assertEquals(special, rows.get(1).get(i));
        assertEquals(Long.toString(Long.MAX_VALUE), rows.get(1).get(4));
    }
}
