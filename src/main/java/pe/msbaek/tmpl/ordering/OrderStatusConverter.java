package pe.msbaek.tmpl.ordering;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/// Stores the status as its name in a plain string column.
/// @Enumerated makes Hibernate put the list of allowed values into the schema (a MySQL enum type
/// or a CHECK constraint), and ddl-auto: update does not extend that list when a value is added,
/// so an existing database rejects the new value. A converter leaves the schema without the list.
@Converter
public class OrderStatusConverter implements AttributeConverter<OrderStatus, String> {

    @Override
    public String convertToDatabaseColumn(OrderStatus status) {
        return status == null ? null : status.name();
    }

    @Override
    public OrderStatus convertToEntityAttribute(String name) {
        return name == null ? null : OrderStatus.valueOf(name);
    }
}
