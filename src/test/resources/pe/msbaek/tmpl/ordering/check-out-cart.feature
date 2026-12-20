Feature: 장바구니 주문 전환
  주문 전환 요청의 응답 시점에는 재고 차감 처리가 끝나 있다.

  # US-1
  Rule: 전환에 성공하면 응답 전에 재고가 차감되고 주문이 확정된다

    Scenario Outline: 예제 <예제>. 전환 요청 하나에서 주문 생성과 재고 차감이 이어진다
      Given 상품 A를 <수량>개 담은 장바구니가 ACTIVE 상태로 저장되어 있다
      And 상품 A의 재고 <재고>개가 저장되어 있다
      When 주문 전환을 요청하면
      Then 이 장바구니의 주문이 하나 생성된다
      And 응답의 주문 상태는 CONFIRMED다
      And 주문은 CONFIRMED 상태다
      And 장바구니는 ORDER_CREATED 상태다
      And 상품 A의 재고는 <차감후재고>개다

      @pending
      Examples:
        | 예제  | 수량 | 재고 | 차감후재고 | 걸리는 규칙                                      |
        | 6a→6b | 2    | 10   | 8          | 대표: 6a·6b가 한 요청에서 이어진다(3, 8, 10, 20) |

      @pending
      Examples:
        | 예제 | 수량 | 재고 | 차감후재고 | 걸리는 규칙                         |
        | C1   | 3    | 3    | 0          | 경계: 수량 = 재고, 차감 후 0(2, 19) |

  # US-1
  Rule: 재고 차감은 주문 생성 뒤에 처리되고 그 결과가 주문 상태를 정한다

    Scenario Outline: 예제 <예제>. 생성된 주문의 재고 차감을 처리한다
      Given 상품 A를 2개 담은 장바구니가 ORDER_CREATED 상태로 저장되어 있다
      And 이 장바구니의 라인으로 만든 주문이 CREATED 상태로 저장되어 있다
      And 상품 A의 재고 <재고>개가 저장되어 있다
      When 주문의 재고 차감이 처리되면
      Then 상품 A의 재고는 <차감후재고>개다
      And 주문은 <주문상태> 상태다
      And 장바구니는 ORDER_CREATED 상태다

      @pending
      Examples:
        | 예제 | 재고 | 차감후재고 | 주문상태  | 걸리는 규칙                         |
        | 6b   | 10   | 8          | CONFIRMED | 6a의 후 상태에서 차감한다(7, 9, 10) |

      @pending
      Examples:
        | 예제 | 재고 | 차감후재고 | 주문상태  | 걸리는 규칙                                       |
        | C2   | 1    | 1          | CANCELLED | 경계: 차감 시점 재고 = 수량 − 1, 거절(16, 17, 19) |

  # US-1
  Rule: 이미 전환된 장바구니와 빈 장바구니는 전환하지 않는다

    @pending
    Scenario: 예제 C4a. 이미 주문으로 전환된 장바구니는 다시 전환하지 않는다
      Given 상품 A를 2개 담은 장바구니가 ORDER_CREATED 상태로 저장되어 있다
      And 상품 A의 재고 10개가 저장되어 있다
      When 주문 전환을 요청하면
      Then 요청은 상태 409로 거부된다
      And 응답 본문은 ProblemDetail 형식이다
      And 주문은 생성되지 않는다
      And 장바구니는 ORDER_CREATED 상태다
      And 상품 A의 재고는 10개다

    @pending
    Scenario: 예제 C4b. 빈 장바구니는 전환하지 않는다
      Given 라인이 없는 장바구니가 ACTIVE 상태로 저장되어 있다
      When 주문 전환을 요청하면
      Then 요청은 상태 409로 거부된다
      And 응답 본문은 ProblemDetail 형식이다
      And 주문은 생성되지 않는다
      And 장바구니는 ACTIVE 상태다

  # US-2
  Rule: 재고가 부족한 상품이 하나라도 있으면 부분 주문도 부분 차감도 일어나지 않는다

    @pending
    Scenario: 예제 7. 전환 시점에 재고가 부족하면 전환을 거부한다
      Given 상품 A를 5개 담은 장바구니가 ACTIVE 상태로 저장되어 있다
      And 상품 A의 재고 3개가 저장되어 있다
      When 주문 전환을 요청하면
      Then 요청은 상태 409로 거부된다
      And 응답 본문은 ProblemDetail 형식이다
      And 주문은 생성되지 않는다
      And 장바구니는 ACTIVE 상태다
      And 상품 A의 재고는 3개다

    @pending
    Scenario: 예제 C5. 전환 시점에 한 라인이라도 재고가 부족하면 어떤 라인도 주문하지 않는다
      Given 상품 A를 2개, 상품 B를 5개 담은 장바구니가 ACTIVE 상태로 저장되어 있다
      And 상품 A의 재고 10개가 저장되어 있다
      And 상품 B의 재고 3개가 저장되어 있다
      When 주문 전환을 요청하면
      Then 요청은 상태 409로 거부된다
      And 응답 본문은 ProblemDetail 형식이다
      And 주문은 생성되지 않는다
      And 장바구니는 ACTIVE 상태다
      And 상품 A의 재고는 10개다
      And 상품 B의 재고는 3개다

    @pending
    Scenario: 예제 C3. 차감 시점에 한 상품이라도 재고가 부족하면 어떤 상품도 차감하지 않는다
      Given 상품 A를 2개, 상품 B를 2개 담은 장바구니가 ORDER_CREATED 상태로 저장되어 있다
      And 이 장바구니의 라인으로 만든 주문이 CREATED 상태로 저장되어 있다
      And 상품 A의 재고 10개가 저장되어 있다
      And 상품 B의 재고 1개가 저장되어 있다
      When 주문의 재고 차감이 처리되면
      Then 상품 A의 재고는 10개다
      And 상품 B의 재고는 1개다
      And 주문은 CANCELLED 상태다
      And 장바구니는 ORDER_CREATED 상태다

  # 규칙 4 (합계 계산 기능의 동작. US-1·US-2에 포함하지 않는다)
  Rule: 주문으로 전환된 장바구니도 합계를 계산할 수 있다

    @pending
    Scenario: 예제 C6. 전환된 장바구니의 합계 계산은 장바구니 상태를 변경하지 않는다
      Given 라인이 8000×1인 장바구니가 ORDER_CREATED 상태로 저장되어 있다
      When 쿠폰·마일리지 없이 합계를 계산하면
      Then 상품 합계는 8000원이다
      And 배송비는 3000원이다
      And 최종 결제 금액은 11000원이다
      And 장바구니는 ORDER_CREATED 상태다

  # US-1
  Rule: 잘못된 요청은 전환하지 않고 거부한다

    @pending
    Scenario: 거부-1. 저장되지 않은 장바구니는 전환하지 않는다
      Given 식별자가 999인 장바구니는 저장되어 있지 않다
      When 식별자 999로 주문 전환을 요청하면
      Then 요청은 상태 404로 거부된다
      And 응답 본문은 ProblemDetail 형식이다

    @pending
    Scenario: 거부-2. 숫자가 아닌 식별자의 요청은 거부한다
      When 식별자 abc로 주문 전환을 요청하면
      Then 요청은 상태 400으로 거부된다
      And 응답 본문은 ProblemDetail 형식이다
