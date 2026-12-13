package com.github.mauricioaniche.ck;

import com.google.common.io.Closer;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class ResultWriter implements AutoCloseable {
    private final Closer outputs = Closer.create();

    private static final String[] CLASS_HEADER = {
            "file",
            "class",
            "type",

            /* OO Metrics */
            "cbo",
            "cboModified",
            "fanin",
            "fanout",
            "wmc",
            "dit",
            "noc",
            "rfc",
            "lcom",
            "lcom*",
            "tcc",
            "lcc",

            /* Method Counting */
            "totalMethodsQty",
            "staticMethodsQty",
            "publicMethodsQty",
            "privateMethodsQty",
            "protectedMethodsQty",
            "defaultMethodsQty",
            "visibleMethodsQty",
            "abstractMethodsQty",
            "finalMethodsQty",
            "synchronizedMethodsQty",

            /* Field Counting */
            "totalFieldsQty",
            "staticFieldsQty",
            "publicFieldsQty",
            "privateFieldsQty",
            "protectedFieldsQty",
            "defaultFieldsQty",
            "finalFieldsQty",
            "synchronizedFieldsQty",

            /* Others */
            "nosi",
            "loc",
            "returnQty",
            "loopQty",
            "comparisonsQty",
            "tryCatchQty",
            "parenthesizedExpsQty",
            "stringLiteralsQty",
            "numbersQty",
            "assignmentsQty",
            "mathOperationsQty",
            "variablesQty",
            "maxNestedBlocksQty",
            "anonymousClassesQty",
            "innerClassesQty",
            "lambdasQty",
            "uniqueWordsQty",
            "modifiers",
            "logStatementsQty"};
    private static final String[] METHOD_HEADER = { 
            "file", 
            "class", 
            "method", 
            "constructor", 
            "line", 
            "cbo", 
            "cboModified",
            "fanin",
            "fanout",
            "wmc", 
            "rfc", 
            "loc",
            "returnsQty", 
            "variablesQty", 
            "parametersQty", 
            "methodsInvokedQty", 
            "methodsInvokedLocalQty", 
            "methodsInvokedIndirectLocalQty", 
            "loopQty", 
            "comparisonsQty", 
            "tryCatchQty",
            "parenthesizedExpsQty", 
            "stringLiteralsQty", 
            "numbersQty", 
            "assignmentsQty", 
            "mathOperationsQty",
            "maxNestedBlocksQty", 
            "anonymousClassesQty", 
            "innerClassesQty", 
            "lambdasQty", 
            "uniqueWordsQty", 
            "modifiers", 
            "logStatementsQty", 
            "hasJavaDoc" };
                          
    private static final String[] VAR_FIELD_HEADER = { "file", "class", "method", "variable", "usage" };
    private final boolean variablesAndFields;

    private CSVPrinter classPrinter;
    private CSVPrinter methodPrinter;
    private CSVPrinter variablePrinter;
    private CSVPrinter fieldPrinter;

    /**
     * Initialise a new ResultWriter that writes to the specified files. Begins by
     * writing CSV headers to each file.
     * 
     * @param classFile    Output file for class metrics
     * @param methodFile   Output file for method metrics
     * @param variableFile Output file for variable metrics
     * @param fieldFile    Output file for field metrics
     * @throws IOException If headers cannot be written
     */
    public ResultWriter(String classFile, String methodFile, String variableFile, String fieldFile, boolean variablesAndFields) throws IOException {
        this.variablesAndFields = variablesAndFields;
        try {
            classPrinter = open(classFile, CLASS_HEADER);
            methodPrinter = open(methodFile, METHOD_HEADER);
            if (variablesAndFields) {
                variablePrinter = open(variableFile, VAR_FIELD_HEADER);
                fieldPrinter = open(fieldFile, VAR_FIELD_HEADER);
            }
        } catch (IOException | RuntimeException | Error failure) {
            try (Closer resources = outputs) {
                throw failure;
            }
        }
    }

    private CSVPrinter open(String file, String[] header) throws IOException {
        FileWriter out = outputs.register(new FileWriter(file));
        return new CSVPrinter(out, CSVFormat.DEFAULT.withHeader(header));
    }

    static void writeInvocations(Path file, Iterable<CKClassResult> results) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.withHeader("file", "class", "caller", "invokedMethod", "count");
        try (Writer out = Files.newBufferedWriter(file);
             CSVPrinter printer = new CSVPrinter(out, format)) {
            for (CKClassResult result : results) {
                for (var caller : result.getMethodInvocations().entrySet()) {
                    for (var call : caller.getValue().entrySet()) {
                        printer.printRecord(result.getFile(), result.getClassName(),
                                caller.getKey(), call.getKey(), call.getValue());
                    }
                }
            }
        }
    }

    /**
     * Print results for a single class and its methods and fields to the
     * appropriate CSVPrinters.
     * 
     * @param result The CKClassResult
     * @throws IOException If output files cannot be written to
     */
    public void printResult(CKClassResult result) throws IOException {

        this.classPrinter.printRecord(
                result.getFile(),
                result.getClassName(),
                result.getType(),

                /* OO Metrics */
                result.getCbo(),
                result.getCboModified(),
                result.getFanin(),
                result.getFanout(),
                result.getWmc(),
                result.getDit(),
                result.getNoc(),
                result.getRfc(),
                result.getLcom(),
                result.getLcomNormalized(),
                result.getTightClassCohesion(),
                result.getLooseClassCohesion(),

                /* Method Counting */
                result.getNumberOfMethods(),
                result.getNumberOfStaticMethods(),
                result.getNumberOfPublicMethods(),
                result.getNumberOfPrivateMethods(),
                result.getNumberOfProtectedMethods(),
                result.getNumberOfDefaultMethods(),
                result.getVisibleMethods().size(),
                result.getNumberOfAbstractMethods(),
                result.getNumberOfFinalMethods(),
                result.getNumberOfSynchronizedMethods(),

                /* Field Counting */
                result.getNumberOfFields(),
                result.getNumberOfStaticFields(),
                result.getNumberOfPublicFields(),
                result.getNumberOfPrivateFields(),
                result.getNumberOfProtectedFields(),
                result.getNumberOfDefaultFields(),
                result.getNumberOfFinalFields(),
                result.getNumberOfSynchronizedFields(),

                /* Others */
                result.getNosi(),
                result.getLoc(),
                result.getReturnQty(),
                result.getLoopQty(),
                result.getComparisonsQty(),
                result.getTryCatchQty(),
                result.getParenthesizedExpsQty(),
                result.getStringLiteralsQty(),
                result.getNumbersQty(),
                result.getAssignmentsQty(),
                result.getMathOperationsQty(),
                result.getVariablesQty(),
                result.getMaxNestedBlocks(),
                result.getAnonymousClassesQty(),
                result.getInnerClassesQty(),
                result.getLambdasQty(),
                result.getUniqueWordsQty(),
                result.getModifiers(),
                result.getNumberOfLogStatements());

        for (CKMethodResult method : result.getMethods()) {
            this.methodPrinter.printRecord(
                    result.getFile(), 
                    result.getClassName(), 
                    method.getMethodName(),
                    method.isConstructor(),
                    method.getStartLine(), 
                    method.getCbo(), 
                    method.getCboModified(), 
                    method.getFanin(), 
                    method.getFanout(), 
                    method.getWmc(), 
                    method.getRfc(), 
                    method.getLoc(),
                    method.getReturnQty(), 
                    method.getVariablesQty(), 
                    method.getParametersQty(),
                    method.getMethodInvocations().size(), 
                    method.getMethodInvocationsLocal().size(), 
                    method.getMethodInvocationsIndirectLocal().size(),
                    method.getLoopQty(), 
                    method.getComparisonsQty(), 
                    method.getTryCatchQty(),
                    method.getParenthesizedExpsQty(), 
                    method.getStringLiteralsQty(), 
                    method.getNumbersQty(),
                    method.getAssignmentsQty(), 
                    method.getMathOperationsQty(), 
                    method.getMaxNestedBlocks(),
                    method.getAnonymousClassesQty(), 
                    method.getInnerClassesQty(), 
                    method.getLambdasQty(),
                    method.getUniqueWordsQty(), 
                    method.getModifiers(), 
                    method.getLogStatementsQty(), 
                    method.getHasJavadoc());

            if(variablesAndFields) {
                for (Map.Entry<String, Integer> entry : method.getVariablesUsage().entrySet()) {
                    this.variablePrinter.printRecord(result.getFile(), result.getClassName(), method.getMethodName(),
                            entry.getKey(), entry.getValue());
                }

                for (Map.Entry<String, Integer> entry : method.getFieldUsage().entrySet()) {
                    this.fieldPrinter.printRecord(result.getFile(), result.getClassName(), method.getMethodName(),
                            entry.getKey(), entry.getValue());
                }
            }
        }
    }

    /**
     * Flush and close resources that were opened to write results. This method
     * should be called after all CKClassResults have been calculated and printed.
     * 
     * @throws IOException If the resources cannot be closed
     */
    public void flushAndClose() throws IOException {
        close();
    }

    @Override
    public void close() throws IOException {
        outputs.close();
    }
}
