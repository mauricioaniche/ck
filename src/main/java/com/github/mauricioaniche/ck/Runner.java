package com.github.mauricioaniche.ck;

import com.github.mauricioaniche.ck.util.FileUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Runner {

	public static void main(String[] args) throws IOException {

		if (args == null || args.length < 1) {
			System.out.println("Usage java -jar ck.jar <project> [useJars [maxFiles [variablesAndFields [outputDir [--verbose] [ignored directories...] [-- literal directories...]]]]]");
			System.exit(1);
		}

		String path = args[0];

		// use jars?
		boolean useJars = false;
		if(args.length >= 2)
			useJars = Boolean.parseBoolean(args[1]);

		// number of files per partition?
		int maxAtOnce = 0;
		if(args.length >= 3)
			maxAtOnce = Integer.parseInt(args[2]);

		// variables and field results?
		boolean variablesAndFields = true;
		if(args.length >= 4)
			variablesAndFields = Boolean.parseBoolean(args[3]);

		// path where the output csv files will be exported
		Path output = Paths.get(args.length >= 5 ? args[4] : "");
		boolean verbose = false;
		boolean literal = false;
		List<String> ignored = new ArrayList<>();
		for (int i = 5; i < args.length; i++) {
			if (!literal && "--".equals(args[i])) {
				literal = true;
			} else if (!literal && "--verbose".equals(args[i])) {
				verbose = true;
			} else {
				ignored.add(args[i]);
			}
		}

		Map<String, CKClassResult> results = new HashMap<>();
		// Keep references for the separate report even if two files declare the same class.
		List<CKClassResult> invocations = verbose ? new ArrayList<>() : null;
		int previousSize = FileUtils.IGNORED_DIRECTORIES.size();
		FileUtils.IGNORED_DIRECTORIES.addAll(ignored);
		try {
			new CK(useJars, maxAtOnce, variablesAndFields, verbose).calculate(path, new CKNotifier() {
				@Override
				public void notify(CKClassResult result) {
					results.put(result.getClassName(), result);
					if (invocations != null) invocations.add(result);
				}

				@Override
				public void notifyError(String sourceFilePath, Exception e) {
					System.err.println("Error in " + sourceFilePath);
					e.printStackTrace(System.err);
				}
			});
		} finally {
			FileUtils.IGNORED_DIRECTORIES.subList(previousSize, previousSize + ignored.size()).clear();
		}

		try (ResultWriter writer = new ResultWriter(
				output.resolve("class.csv").toString(),
				output.resolve("method.csv").toString(),
				output.resolve("variable.csv").toString(),
				output.resolve("field.csv").toString(),
				variablesAndFields)) {
			for (CKClassResult result : results.values()) {
				writer.printResult(result);
			}
		}
		if (invocations != null) {
			invocations.sort(Comparator.comparing(CKClassResult::getFile).thenComparing(
					CKClassResult::getClassName, Comparator.nullsFirst(Comparator.naturalOrder())));
			ResultWriter.writeInvocations(output.resolve("method-invocations.csv"), invocations);
		}
		System.out.println("Metrics extracted!!!");
	}
}
