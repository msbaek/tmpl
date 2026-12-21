package pe.msbaek.tmpl.orderprocessing;

import java.util.List;
import java.util.stream.LongStream;

/// Test Data Builder of Customer. The default is a customer without past orders who lives in Busan.
class CustomerBuilder {

    private int pastOrders = 0;
    private Address address = new Address("KOREA", "BUSAN");

    static CustomerBuilder aCustomer() {
        return new CustomerBuilder();
    }

    CustomerBuilder withPastOrders(int pastOrders) {
        this.pastOrders = pastOrders;
        return this;
    }

    CustomerBuilder livingIn(String country, String city) {
        this.address = new Address(country, city);
        return this;
    }

    Customer build() {
        List<Long> orderHistory = LongStream.rangeClosed(1, pastOrders).boxed().toList();
        return new Customer("홍길동", "hong@example.com", orderHistory, address, "CARD");
    }
}
