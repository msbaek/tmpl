# AI와 Pair로 CheckOutCart를 TDD로 구현하기 (Web App)

경계 기록: docs/cart-boundaries.md
요구사항 원천: docs/cart-plan-input.md (§2b 주문 전환)

## 전체적인 절차
- [ ] 1. 앵커 작성 (규칙 + 예제 검산표 + 미확정)
- [ ] 2. 인수 테스트 셋업 (.feature + Runner, 미구현은 @pending — .feature가 시나리오의 실행되는 정본)
- [ ] 3. Walking Skeleton 구현
- [ ] 4. 테스트 구현 (RGB 사이클 — 각 Green이 자기 시나리오 @pending 해제)
- [ ] 5. JPA Repository 완성 (계약 테스트로 InMemory와 동등성 검증)
- [ ] 6. DSL 개선 (Steps·Protocol Driver·Test Data Builder)
- [ ] 7. 적대적 리뷰 (high 기어 또는 폭발 반경(blast radius) high-stakes 시 — 5·6을 마친 뒤 실행, diff가 전체 구현을 포함해야 함)
- [ ] 8. 하드닝 게이트 (① CRAP·DRY 분석 → ② /system-wide-refactoring → ③ mutation 대표 파일 1개 — 제안만, 실행은 사용자 결정)

## 규칙

## 예제 (검산표)

## 미확정

## 진행 기록

기어: mid (폭발 반경(blast radius) high-stakes: 상태 전이와 재고 차감 — 완료 시 적대적 리뷰) / 시작 커밋: 3026341

mid 기어의 사이클별 사용자 검토는 메인 세션의 diff 검토로 대체한다. 사용자가 질문 최소화를 지시했다(2026-12-19). 커밋 단위는 mid 그대로다(테스트 1개의 Red·Green·Blue가 커밋 1개).

## 배움 로그
