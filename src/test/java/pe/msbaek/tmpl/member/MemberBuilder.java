package pe.msbaek.tmpl.member;

/// Test Data Builder: tests name only the attributes they care about; the rest are
/// sensible defaults. As Member grows, new attributes get a default here and existing
/// tests keep compiling.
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
