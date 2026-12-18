package pe.msbaek.tmpl.member;

/// Test Data Builder: a test names only the attributes it cares about; the rest are defaults.
/// Its only caller today is MemberInMemoryApiTest, which sets both attributes.
/// MemberApiTest seeds with @Sql, and the contract tests construct Member directly.
/// As Member grows, a new attribute gets a default here, and callers that do not set it keep compiling.
class MemberBuilder {

    private Long id = 1L;
    private String name = "백명석";

    static MemberBuilder aMember() {
        return new MemberBuilder();
    }

    MemberBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    MemberBuilder withName(String name) {
        this.name = name;
        return this;
    }

    Member build() {
        return new Member(id, name);
    }
}
