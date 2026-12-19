package pe.msbaek.tmpl.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/// Added in step 8 (hardening gate): mutation testing showed that no test asserted this
/// class. Its output was only exercised as a side effect of SQL logging in real-DB tests,
/// so every mutant either survived or was "killed" by a timeout.
/// The whole rendered block is approved, because the value of this class is its layout.
class PrettySqlFormatterTest {

    private final PrettySqlFormatter formatter = new PrettySqlFormatter();

    private String format(String sql) {
        return formatter.formatMessage(7, "", 3, "statement", "", sql, "");
    }

    @Test
    @DisplayName("select 문을 category·소요 시간·connection id가 있는 상자 블록으로 그린다")
    void formatsSelectAsBoxedBlock() {
        Approvals.verify(format("  select m.id, m.name from member m where m.id=1  "));
    }

    @Test
    @DisplayName("create·alter·drop·comment 문은 DDL 포매터로 그린다")
    void formatsDdlStatementsWithDdlFormatter() {
        Approvals.verifyAll("ddl", new String[] {
                "CREATE TABLE member (id bigint not null, name varchar(255), primary key (id))",
                "alter table member add column email varchar(255)",
                "drop table member",
                "comment on table member is 'members'"
        }, this::format);
    }

    @Test
    @DisplayName("6자보다 짧은 문장도 예외 없이 그린다")
    void formatsStatementShorterThanDdlKeyword() {
        Approvals.verify(format("show"));
    }

    @Test
    @DisplayName("sql이 null이거나 공백이면 빈 문자열을 돌려준다")
    void returnsEmptyStringForNullOrBlankSql() {
        assertThat(format(null)).isEmpty();
        assertThat(format("   ")).isEmpty();
    }
}
