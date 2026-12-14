package com.team.resume.console;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.resume.analysis.AnalysisService;
import com.team.resume.batch.CsvExporter;
import com.team.resume.model.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.*;
import java.util.*;

@Component
@Profile("console")
public record ConsoleRunner(AnalysisService service, CsvExporter exporter, ObjectMapper mapper) implements CommandLineRunner {
    public void run(String... args) throws IOException {
        Scanner input = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8);
        AnalysisMode mode = AnalysisMode.BASIC;
        AnalysisResponse last = null;
        while (true) {
            System.out.println("ResumeX | " + mode + " | 1 粘贴  2 单文件  3 切换模式  4 批量  5 导出 CSV  0 退出");
            if (!input.hasNextLine()) return;
            String choice = input.nextLine().strip();
            try {
                switch (choice) {
                    case "0" -> { return; }
                    case "3" -> mode = mode == AnalysisMode.BASIC ? AnalysisMode.HR : AnalysisMode.BASIC;
                    case "5" -> {
                        if (last == null) System.out.println("请先批量抽取");
                        else {
                            Path path = Path.of("resume-analyses-" + last.analysisId() + ".csv");
                            Files.write(path, exporter.export(last), StandardOpenOption.CREATE_NEW);
                            System.out.println(path.toAbsolutePath());
                        }
                    }
                    case "1", "2", "4" -> {
                        String job = null;
                        if (mode == AnalysisMode.HR) {
                            System.out.println("岗位描述（回车跳过）");
                            job = input.nextLine();
                        }
                        AnalysisResponse result;
                        if (choice.equals("1")) {
                            System.out.println("粘贴简历，单独一行 . 结束");
                            StringJoiner text = new StringJoiner("\n");
                            while (input.hasNextLine()) {
                                String line = input.nextLine();
                                if (line.equals(".")) break;
                                text.add(line);
                            }
                            result = service.paste(mode, text.toString(), job);
                        } else {
                            System.out.println("每行一个文件路径，批量时空行结束");
                            List<AnalysisService.Upload> files = new ArrayList<>();
                            while (input.hasNextLine()) {
                                String line = input.nextLine();
                                if (line.isBlank()) break;
                                Path path = Path.of(line);
                                files.add(new AnalysisService.Upload(path.getFileName().toString(), () -> Files.newInputStream(path)));
                                if (choice.equals("2")) break;
                            }
                            result = service.batch(mode, files, job);
                            if (choice.equals("4")) last = result;
                        }
                        System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
                    }
                    default -> System.out.println("请输入 0 至 5");
                }
            } catch (IOException | RuntimeException failure) {
                System.out.println("处理失败：" + failure.getClass().getSimpleName());
            }
        }
    }
}
