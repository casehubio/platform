# Data model: travel

Derived from the dominant domains of the external rule corpus: the IBM airline / retail examples (customers, purchases, flights, trips), the EU-Rent car-rental rules (rentals, drivers, branches) and the event-stream examples (purchases, sensor-like readings, withdrawals).

## Entities

- **Customer**: name (text), age (number), category (gold | silver | bronze), balance (money), credit limit (money), trips (list of Trip), flights (list of Flight), coupons (list of Coupon), rentals (list of Rental)
- **Trip**: start date (date), end date (date), customer (Customer), tickets (list of Ticket)
- **Ticket**: price (money), trip (Trip)
- **Coupon**: amount (money), customer (Customer)
- **Flight**: number (text), status (scheduled | departed | arrived | cancelled), scheduled departure (time), scheduled arrival (time), capacity (number), origin (Airport), destination (Airport), passengers (list of Customer)
- **Airport**: code (text), country (text), flights (list of Flight)
- **Order**: total (money), status (new | shipped | delivered | late), placed (time), customer (Customer), items (list of Item)
- **Item**: name (text), price (money), cost (money), order (Order)
- **Rental**: status (reserved | open | returned), start date (date), end date (date), renter (Customer), pickup branch (Branch), return branch (Branch), drop-off branch (Branch), drivers (list of Driver), car (Car)
- **Driver**: name (text), barred (yes/no), qualified (yes/no), rental (Rental)
- **Branch**: name (text), country (text)
- **Car**: odometer (number), service mileage (number), country (text)
- **Sensor**: name (text), threshold (number), readings (list of reading)
- **Account**: number (text), balance (money), customer (Customer)

## Events

- **purchase**: customer (Customer), amount (money), time (time)
- **return**: customer (Customer), amount (money), time (time)
- **departure**: flight (Flight), time (time)
- **arrival**: flight (Flight), time (time)
- **bag loading**: flight (Flight), time (time) — clause: `a bag is loaded`
- **rescheduling**: flight (Flight), time (time) — clause: `a flight is rescheduled`
- **reading**: sensor (Sensor), value (number), time (time)
- **withdrawal**: account (Account), amount (money), time (time)
- **login**: account (Account), time (time)
- **fraud warning**: account (Account), time (time)

## Actions

- `report <thing>`
- `alert <operations | compliance | customer service> about <thing>`
- `give <Customer> a discount of <number>`
- `mark <Order> as late`
- `reject <thing>`
- `set <property> to <value>`
