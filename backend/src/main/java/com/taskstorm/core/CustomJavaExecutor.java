
package com.taskstorm.core;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

public class CustomJavaExecutor {

    public String compileAndRun(String sourceCode) throws Exception {

        if (sourceCode == null || sourceCode.isBlank()) {
            throw new IllegalArgumentException("Java code cannot be empty.");
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();

        if (compiler == null) {
            throw new IllegalStateException(
                    "Java compiler not found. Please use a JDK."
            );
        }

        Path tempDirectory = Files.createTempDirectory("taskstorm-java-");

        try {
            Path sourceFile = tempDirectory.resolve("Main.java");

            Files.writeString(
                    sourceFile,
                    sourceCode,
                    StandardCharsets.UTF_8
            );

            ByteArrayOutputStream compilerOutput =
                    new ByteArrayOutputStream();

            int compileResult = compiler.run(
                    null,
                    compilerOutput,
                    compilerOutput,
                    "-d",
                    tempDirectory.toString(),
                    sourceFile.toString()
            );

            if (compileResult != 0) {
                throw new Exception(
                        "COMPILATION FAILED:\n"
                                + compilerOutput.toString(StandardCharsets.UTF_8)
                );
            }

            ProcessBuilder processBuilder = new ProcessBuilder(
                    "java",
                    "-cp",
                    tempDirectory.toString(),
                    "Main"
            );

            processBuilder.directory(tempDirectory.toFile());

            Process process = processBuilder.start();

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ByteArrayOutputStream errors = new ByteArrayOutputStream();

            Thread outputReader = new Thread(() -> {
                try {
                    process.getInputStream().transferTo(output);
                } catch (IOException ignored) {
                }
            });

            Thread errorReader = new Thread(() -> {
                try {
                    process.getErrorStream().transferTo(errors);
                } catch (IOException ignored) {
                }
            });

            outputReader.start();
            errorReader.start();

            boolean finished = process.waitFor(10, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                throw new Exception("EXECUTION TIMEOUT: Maximum 10 seconds.");
            }

            outputReader.join();
            errorReader.join();

            String programOutput =
                    output.toString(StandardCharsets.UTF_8);

            String errorOutput =
                    errors.toString(StandardCharsets.UTF_8);

            if (process.exitValue() != 0) {
                throw new Exception(
                        "RUNTIME ERROR:\n" + errorOutput
                );
            }

            if (!errorOutput.isBlank()) {
                return programOutput
                        + "\n\nProgram warnings/errors:\n"
                        + errorOutput;
            }

            return programOutput.isBlank()
                    ? "Program executed successfully. No output."
                    : programOutput;

        } finally {
            deleteDirectory(tempDirectory.toFile());
        }
    }

    private void deleteDirectory(File directory) {

        if (directory == null || !directory.exists()) {
            return;
        }

        File[] files = directory.listFiles();

        if (files != null) {
            for (File file : files) {
                deleteDirectory(file);
            }
        }

        directory.delete();
    }
}
