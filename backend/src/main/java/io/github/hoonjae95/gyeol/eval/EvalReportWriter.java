package io.github.hoonjae95.gyeol.eval;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.eval.EvalMetrics.GuardSummary;
import io.github.hoonjae95.gyeol.eval.EvalMetrics.HitRate;
import io.github.hoonjae95.gyeol.eval.EvalMetrics.ModeSummary;
import io.github.hoonjae95.gyeol.eval.EvalReport.CategorySummary;
import io.github.hoonjae95.gyeol.eval.EvalReport.QuestionResult;
import io.github.hoonjae95.gyeol.eval.EvalReport.Setting;

/**
 * 평가 결과를 마크다운으로 남긴다. 실행마다 시각이 붙은 파일 + 최신본(latest.md)을 쓴다.
 */
@Component
public class EvalReportWriter {

	static final String LATEST_FILE = "latest.md";
	private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
	private static final String NEW_LINE = "\n";
	private static final String MISS_MARK = "-";

	public Path write(EvalReport report, Path resultsDir) throws IOException {
		Files.createDirectories(resultsDir);
		String markdown = render(report);
		Path file = resultsDir.resolve("eval-" + FILE_TIME.format(report.executedAt()) + ".md");
		Files.writeString(file, markdown, StandardCharsets.UTF_8);
		Files.writeString(resultsDir.resolve(LATEST_FILE), markdown, StandardCharsets.UTF_8);
		return file;
	}

	String render(EvalReport report) {
		StringBuilder md = new StringBuilder(4096);
		md.append("# 검색 평가 결과").append(NEW_LINE).append(NEW_LINE);
		md.append("- 실행 시각: ").append(report.executedAt()).append(NEW_LINE);
		for (Setting setting : report.settings()) {
			md.append("- ").append(setting.name()).append(": `").append(setting.value()).append('`').append(NEW_LINE);
		}
		report.categories().forEach(category -> appendModes(md, category));
		appendGuard(md, report.guard());
		appendQuestions(md, report);
		return md.toString();
	}

	private static void appendModes(StringBuilder md, CategorySummary category) {
		List<ModeSummary> modes = category.modes();
		if (modes.isEmpty()) {
			return;
		}
		md.append(NEW_LINE).append("## 검색 방식별 — ").append(category.category()).append(" (")
			.append(modes.get(0).total()).append("개)").append(NEW_LINE)
			.append(NEW_LINE)
			.append("| 방식 |");
		modes.get(0).hitRates().forEach(rate -> md.append(" Recall@").append(rate.k()).append(" |"));
		md.append(" MRR |").append(NEW_LINE).append("|---|");
		modes.get(0).hitRates().forEach(rate -> md.append("---|"));
		md.append("---|").append(NEW_LINE);
		for (ModeSummary mode : modes) {
			md.append("| ").append(mode.mode()).append(" |");
			for (HitRate rate : mode.hitRates()) {
				md.append(' ').append(percent(rate.rate())).append(" |");
			}
			md.append(' ').append(decimal(mode.mrr())).append(" |").append(NEW_LINE);
		}
	}

	private static void appendGuard(StringBuilder md, GuardSummary guard) {
		md.append(NEW_LINE).append("## 근거 가드").append(NEW_LINE).append(NEW_LINE)
			.append("| 구분 | 결과 |").append(NEW_LINE).append("|---|---|").append(NEW_LINE)
			.append("| 범위 안 질문 통과 (답변 진행) | ").append(guard.inScopePassed()).append(" / ")
			.append(guard.inScopeTotal()).append(" |").append(NEW_LINE)
			.append("| 범위 밖 질문 차단 (상담원 안내) | ").append(guard.outOfScopeBlocked()).append(" / ")
			.append(guard.outOfScopeTotal()).append(" |").append(NEW_LINE);
	}

	private static void appendQuestions(StringBuilder md, EvalReport report) {
		List<String> modeNames = report.categories().isEmpty() ? List.of()
			: report.categories().get(0).modes().stream().map(ModeSummary::mode).toList();
		md.append(NEW_LINE).append("## 질문별 (첫 적중 순위, ").append(MISS_MARK).append(" = 못 찾음)").append(NEW_LINE)
			.append(NEW_LINE)
			.append("| id | 질문 |");
		modeNames.forEach(name -> md.append(' ').append(name).append(" |"));
		md.append(" 가드 | 벡터 최고점 | 키워드 최고점 |").append(NEW_LINE).append("|---|---|");
		modeNames.forEach(name -> md.append("---|"));
		md.append("---|---|---|").append(NEW_LINE);
		for (QuestionResult result : report.questions()) {
			EvalQuestion question = result.question();
			md.append("| ").append(question.id()).append(" | ").append(question.question().replace("|", "\\|"))
				.append(" |");
			for (String name : modeNames) {
				md.append(' ').append(rankText(question, result.rankByMode().get(name))).append(" |");
			}
			md.append(' ').append(guardText(question, result.guardPassed())).append(" | ")
				.append(decimal(result.topVector())).append(" | ").append(decimal(result.topKeyword())).append(" |")
				.append(NEW_LINE);
		}
	}

	private static String rankText(EvalQuestion question, Integer rank) {
		if (question.outOfScope()) {
			return "(범위 밖)";
		}
		return rank == null || rank == EvalMetrics.MISS ? MISS_MARK : rank.toString();
	}

	private static String guardText(EvalQuestion question, boolean passed) {
		boolean correct = question.outOfScope() != passed;
		return (passed ? "통과" : "차단") + (correct ? "" : " ⚠️");
	}

	private static String percent(double ratio) {
		return String.format(Locale.ROOT, "%.0f%%", ratio * 100);
	}

	private static String decimal(double value) {
		return String.format(Locale.ROOT, "%.3f", value);
	}
}
