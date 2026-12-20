-- Fixed id 900001. Inserting an explicit id moves the table's AUTO_INCREMENT past it, so ids generated
-- afterwards are larger and never collide with it.
-- Only this cart's own rows are deleted; rows of other tests and scenarios are left alone.
delete from cart_line where cart_id = 900001;
delete from cart where id = 900001;
insert into cart (id) values (900001);
insert into cart_line (cart_id, product_id, unit_price, quantity) values (900001, 1, 8000, 1);
