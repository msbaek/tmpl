package pe.msbaek.tmpl.member;

import org.springframework.data.jpa.repository.JpaRepository;

interface MemberRepositoryJpa extends JpaRepository<Member, Long> {
}
