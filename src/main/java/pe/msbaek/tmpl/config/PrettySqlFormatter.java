package pe.msbaek.tmpl.config;

import com.p6spy.engine.spy.appender.MessageFormattingStrategy;
import org.hibernate.engine.jdbc.internal.FormatStyle;

/**
 * Renders every statement p6spy intercepts as an indented, boxed SQL block
 * so that a single query is readable at a glance in the console.
 */
public class PrettySqlFormatter implements MessageFormattingStrategy {

    private static final String LINE = "─".repeat(100);

    @Override
    public String formatMessage(int connectionId, String now, long elapsed, String category, String prepared, String sql, String url) {
        if (sql == null || sql.isBlank()) {
            return "";
        }
        String trimmed = sql.trim();
        String formatted = isDdl(trimmed)
                ? FormatStyle.DDL.getFormatter().format(trimmed)
                : FormatStyle.BASIC.getFormatter().format(trimmed);
        return "\n┌%s\n│ %s | %d ms | conn %d\n│%s\n└%s".formatted(
                LINE, category, elapsed, connectionId, formatted.replace("\n", "\n│"), LINE);
    }

    private boolean isDdl(String sql) {
        String head = sql.substring(0, Math.min(6, sql.length())).toLowerCase();
        return head.startsWith("create") || head.startsWith("alter") || head.startsWith("drop") || head.startsWith("commen");
    }
}
