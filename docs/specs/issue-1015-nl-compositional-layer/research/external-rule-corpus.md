# External rule corpus: real business-rule examples from existing systems and the literature

Purpose: a test corpus of rules that other people wrote for other systems, to check which constructs real rules need and whether a structured English for rules can express them. Compiled 2026-11-29 from web sources only. Every example was taken from a page that was actually retrieved; the URL is given with each one and section 6 says how much of each page was read.

Transcription conventions: originals are verbatim, shortened where long. `...` on a line of its own, or inside a pattern, marks an elision of mine (mostly print statements and comments). Typographic quotes from PDFs and HTML were normalised to ASCII, and sentences wrapped across PDF lines were re-joined. A line such as `# ticketing.dsl` is my label for a second file. The one-sentence intent under each example is my paraphrase, not source text. Tags were assigned by me.

Corpus size: **150 examples** (IBM 29, DRL 38, ESP 22, SID 7, FLK 3, SBVR 14, RS 6, DMN 7, ACE 3, LE 6, CAT 5, OPA 9, COR 1).

Prefix key: IBM = IBM BAL family (ODM Decision Server Rules, Automation Decision Services, Decision Server Insights); DRL = Drools; ESP = Esper; SID = Siddhi; FLK = Flink; SBVR = SBVR Structured English (EU-Rent); RS = RuleSpeak; DMN = DMN/FEEL; ACE = Attempto Controlled English; LE = Logical English; CAT = Catala; OPA = Oracle Policy Automation / Intelligent Advisor; COR = Corticon. Ids are not contiguous: fourteen low-value examples were dropped after numbering to keep the corpus within range.

## 1. Corpus

### IBM-01

- Source: IBM ODM Decision Server Rules, Getting Started tutorial (Miniloan), BAL
- URL: https://public.dhe.ibm.com/software/websphere/dmanager/PDF/87/odm_dserver_rules_gs_ibmbook.pdf
- Intent: A loan above one million is rejected with an explanatory message.
- Tags: comparison, multiple-actions, modify/insert/retract

```
if
  the amount of 'the loan' is more than 1,000,000
then
   add "The loan cannot exceed 1,000,000" to the messages of 'the loan';
   reject 'the loan' ;
```

### IBM-02

- Source: IBM Automation Decision Services rule language (BAL family)
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.develop/authoring_logic_topics/con_brules_basics.html
- Intent: A customer whose cart is worth more than 200 gets a 15 discount, otherwise 5.
- Tags: comparison, else-branch, join-2-types, default-value

```
definitions
	set cart to the shopping cart of customer;
if
	the value of cart is more than 200
then
	set discount to 15;
else
	set discount to 5;
```

### IBM-03

- Source: IBM ODM Decision Server Insights (event rules, BAL family)
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_rule_var_types.html
- Intent: When a purchase arrives whose customer is Gold and whose cart is worth more than 200, apply a super discount.
- Tags: comparison, enum-state, join-3plus-types, correlation-by-key

```
when a purchase event occurs, called 'the purchase'
definitions
	set 'loyal customer' to the customer of 'the purchase'
		where the category of this customer is Gold;
if
	the value of the shopping cart of 'loyal customer' is more than 200
then
	print "Apply super discount";
```

### IBM-04

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_rule_var_types.html
- Intent: Two flights of the same customer, where the second departs after the first arrives but less than an hour later, mean a transit time under one hour.
- Tags: same-type-multi, self-join-inequality, correlation-by-key, date-arithmetic, date-to-date, join-2-types

```
definitions
    set 'flight1' to a flight in the flights of 'the customer';
    set 'flight2' to a flight in the flights of 'the customer'
        where the scheduled departure time of this flight is after the scheduled arrival time of 'flight1';
if
    the scheduled departure time of 'flight2' is before 1 hour after the scheduled arrival time of 'flight1'
then
    print "less than 1 hour of transit time";
```

### IBM-05

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_rule_var_types.html
- Intent: A return that falls in the same calendar week as an earlier purchase event (for the same bound entity) triggers an action.
- Tags: join-2-types, date-to-date, temporal-window, correlation-by-key

```
when a return event occurs, called 'the return'
definitions
	set 'the purchase' to a purchase event;
if
	'the return' is in the same calendar week as 'the purchase'
then...
```

### IBM-06

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_rule_var_types.html
- Intent: From the Gold passengers boarded on a flight, pick one aged at most 15 and one aged at least 65.
- Tags: same-type-multi, filtered-aggregate, collection-membership, comparison, enum-state, join-2-types

```
definitions
    set 'gold customers' to all customers in the boarded passengers of 'the flight'
        where the category of each customer is Gold;
    set 'junior gold customer' to a customer in 'gold customers'
        where the age of this customer is at most 15;
    set 'senior gold customer' to a customer in 'gold customers'
        where the age of this customer is at least 65;
```

### IBM-07

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_def_rule_variables.html
- Intent: For each item of a purchase that costs more than 10000, report an expensive-item purchase (fires once per matching item).
- Tags: join-2-types, comparison, collection-membership, every/re-arming

```
definitions
   set 'some purchase' to a purchase;
   set 'some item' to an item in the items of 'some purchase';
if
   the price of 'some item' is more than 10000
then
   print "purchase with expensive item";
```

### IBM-08

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_write_def_rule_variables.html
- Intent: A purchase that contains at least one item costing more than 10000 is reported once.
- Tags: existence, join-2-types, comparison, collection-membership

```
definitions
   set 'some purchase' to a purchase;
if
   if there is at least one item in the items of 'some purchase'
      where the price of this item is more than 10000
then
   print "purchase with expensive item";
```

### IBM-09

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_all_objects.html
- Intent: If the customer's coupons add up to at least 150, grant 10% off the next trip.
- Tags: sum/min/max/avg, join-2-types, comparison

```
if
    the total amount of all coupons in the coupons of customer is at least 150
then
    print "10% discount on the next trip";
```

### IBM-10

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_all_objects.html
- Intent: The average ticket price of a trip lies between 100 and 200.
- Tags: sum/min/max/avg, join-2-types, comparison

```
if
    the average price of all tickets in the tickets of trip is between 100 and 200
then
    print "The average price of all the tickets of this trip is between 100 and 200";
```

### IBM-11

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_at_least_number_objects.html
- Intent: The bank has at least ten Gold customers.
- Tags: count, filtered-aggregate, enum-state, join-2-types

```
if
   there are at least 10 customers in the customers of bank
      where the category of each customer is Gold
then...
```

### IBM-12

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_at_least_one_object.html
- Intent: Among the bank's Gold customers there is at least one aged 60 or more.
- Tags: existence, filtered-aggregate, collection-membership, enum-state, comparison, join-2-types

```
definitions
  set 'gold customers' to all customers in the customers of bank
      where the category of each customer is Gold;
if
   there is at least one customer in 'gold customers'
        where the age of this customer is at least 60,
then...
```

### IBM-13

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_attribute_of_list.html
- Intent: If any customer has an address in France, include EU countries.
- Tags: existence, collection-membership, join-2-types

```
if
   the countries of the addresses of customers contain "France"
then
   set decision to "include EU countries";
```

### IBM-14

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_there_is_no_object.html
- Intent: The bank has no customer aged 60 or over.
- Tags: absence, negation, join-2-types, comparison

```
if
   there is no customer in the customers of bank where the age of this customer is at least 60
then...
```

### IBM-16

- Source: IBM Automation Decision Services rule language
- URL: https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ref_lang_is_defined_undefined.html
- Intent: When no shopping cart was supplied, report that fact instead of silently skipping.
- Tags: null-check, default-value

```
if 'shopping cart' is undefined then print "No shopping cart provided" ;
```

### IBM-17

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_multiple_events.html
- Intent: On a purchase, if at least three earlier purchases by the same customer happened in the last seven days, flag it.
- Tags: count, temporal-window, same-type-multi, correlation-by-key, every/re-arming

```
when a purchase event occurs
if
   the number of purchase events during the last period of 7 days is at least 3
then
   print "At least 3 purchases in a week";
```

### IBM-18

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_multiple_events.html
- Intent: On a purchase, if the customer's remembered purchases total more than 300, give 10% off and promote the customer to Gold.
- Tags: sum/min/max/avg, multiple-actions, modify/insert/retract, join-2-types, correlation-by-key, temporal-window

```
when a purchase event occurs
if
   the total amount of all purchase events is more than 300
then
   print "Apply 10% discount on this purchase";
   set the loyalty status of 'the customer' to Gold;
```

### IBM-19

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_multiple_events.html
- Intent: On a zone entry, find the immediately preceding zone entry within the last 20 minutes (no other entry after it) and act if it was into ZONE001.
- Tags: same-type-multi, absence, temporal-window, sequence, self-join-inequality, join-2-types, multiple-actions

```
when a zone enter occurs , called LAST
definitions
   set 'previous zone enter' to a zone enter during the last period of 20 minutes before LAST ;
if
   there is no zone enter
      where this zone enter is after 'previous zone enter' ,
   and the zone id of the zone of 'previous zone enter' is "ZONE001"
then
   print "Current zone enter is: " + the timestamp of LAST ;
   print "Previous zone enter is: " + the timestamp of 'previous zone enter' ;
```

### IBM-20

- Source: IBM ODM Decision Server Insights (shared aggregates)
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_local_agg_in_rules.html
- Intent: Define a per-customer purchase count kept for 30 days; a customer with fewer than ten purchases in the last week is reported.
- Tags: count, temporal-window, correlation-by-key, backward-chaining/definition, join-2-types

```
the purchase count of a customer is aggregated from purchase events,
   where this customer comes from the customer of each purchase event
   as the number of purchase events
   available for 30 days.

if
   the purchase count of 'the customer' over the last period of 1 week is less than 10
then
   print "The customer made" + the purchase count of 'the customer' + "purchases last week."
```

### IBM-21

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_schedule_rule.html
- Intent: Every day at midnight, warn if the account balance is negative.
- Tags: comparison, date-arithmetic, every/re-arming

```
if
    the time of day of now is 12:00:00 AM
    and the balance of 'the account' is less than 0
then
    print "Warning: the balance of the account is 0" ;
```

### IBM-22

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_detect_missing_events.html
- Intent: One day after a purchase over 1000, act if no further purchase followed it during that day.
- Tags: absence-in-window/timeout, count, temporal-window, same-type-multi, comparison

```
when a purchase event has occurred 1 day ago, called 'recent purchase'
where the amount of 'recent purchase' is more than 1000
if
    the number of purchase events during the period of 1 day after 'recent purchase' is 0
then
    print "No other purchase events after the recent purchase"
```

### IBM-23

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_detect_missing_events.html
- Intent: When a user's trial period (a per-user duration) has elapsed since account creation with no purchase, notify that the trial has expired.
- Tags: absence-in-window/timeout, count, join-3plus-types, date-arithmetic, string-op

```
when a create account event has occurred,after a delay of the trial period of 'the user',
if
    the number of purchase events is 0
then
    print "The trial period of " + the name of 'the user' + "has expired. The user must purchase the service to continue using it."
```

### IBM-24

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_detect_missing_events.html
- Intent: At a flight's scheduled arrival time, report a missing arrival if no arrival event has been received.
- Tags: absence-in-window/timeout, absence, join-2-types, date-to-date

```
definitions
    set 'the flight departure' to a flight departure event;
if
    now is at the same time as the scheduled arrival time of 'the flight departure'
    and there is no flight arrival event
then
    print "Missing flight arrival event";
```

### IBM-25

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_when_has_occured.html
- Intent: Once an order's normal delivery time has passed and it is still not delivered, mark the order late.
- Tags: absence-in-window/timeout, enum-state, negation, modify/insert/retract, date-arithmetic

```
when a pizza order has occurred,
after a delay of the normal delivery time of this pizza order,
if
    the order status of 'the order' is not DELIVERED
then
    make it true that 'the order' is late;
```

### IBM-26

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_time_compare_points.html
- Intent: If a flight was rescheduled after its bags were loaded, ask for the bags to be unloaded (evaluated five minutes after the rescheduling).
- Tags: join-2-types, sequence, date-to-date, temporal-window

```
when a flight rescheduled event has occurred 5 minutes ago, called 'the flight rescheduled'
definitions
    set 'the bag loaded' to a bag loaded event;
if
    'the flight rescheduled' is after 'the bag loaded'
then
    print "The flight is rescheduled, please unload the bags from the plane";
```

### IBM-27

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_time_compare_point_duration.html
- Intent: A purchase made more than two hours after the flight's departure event is reported.
- Tags: join-2-types, sequence, date-arithmetic, date-to-date

```
when a purchase event occurs
definitions
    set 'the departure time' to a flight departure event;
if
    this purchase event is after 2 hours after 'the departure time'
then
    print "A passenger made a purchase more than 2 hours after the flight departure.";
```

### IBM-28

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_time_compare_periods.html
- Intent: Two trips of the same customer whose periods overlap mean the customer is overbooked.
- Tags: same-type-multi, correlation-by-key, date-to-date, join-2-types

```
definitions
    set 'Trip1' to a trip in the trips of 'the customer';
    set 'Trip2' to a trip in the trips of 'the customer';
    set 'the first trip' to the period between the start of 'Trip1' and the end of 'Trip1';
    set 'the second trip' to the period between the start of 'Trip2' and the end of 'Trip2';
if
    'the first trip' overlaps with 'the second trip'
then
    print "overbooked travel agenda";
```

### IBM-29

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_time_compare_units.html
- Intent: When an airport closes, every flight of that airport scheduled to depart the same calendar day is affected.
- Tags: join-3plus-types, date-to-date, correlation-by-key

```
when an airport closed event occurs
definitions
    set 'the flight' to a flight in the flights of 'the airport';
if
    this airport closed event is on the same calendar day as the scheduled departure time of 'the flight'
then
    print "The departure airport is closed on the day of the flight.";
```

### IBM-30

- Source: IBM ODM Decision Server Insights
- URL: https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/con_time_compare_units.html
- Intent: For a customer's trip, if total purchases made strictly between its first and last day divided by the trip length in days exceeds 1000, daily spending is high.
- Tags: sum/min/max/avg, filtered-aggregate, arithmetic, date-arithmetic, date-to-date, join-3plus-types, temporal-window

```
definitions
  set 'the trip' to a trip in the trips of 'the customer';
  set 'on-trip purchases' to all purchase events where
    the calendar day of each purchase event is after the start of 'the trip'
      and
    the calendar day of each purchase event is before the end of 'the trip';
if the total amount of 'on-trip purchases'/
   the duration between the start of 'the trip' and the end of 'the trip' in days
   is more than 1000
then print "Average spending per day is high";
```

### DRL-01

- Source: Drools examples: backward chaining
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/backwardchaining/BC-Example.drl
- Intent: A thing is contained in a place if it is directly located there, or located in something that is itself contained in that place.
- Tags: backward-chaining/definition, recursion, same-type-multi

```
query isContainedIn( String x, String y )
  Location( x, y; )
  or
  ( Location( z, y; ) and isContainedIn( x, z; ) )
end
```

### DRL-02

- Source: Drools examples: backward chaining
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/backwardchaining/BC-Example.drl
- Intent: On request, list every thing that is (transitively) in the Office.
- Tags: backward-chaining/definition, recursion, join-2-types

```
rule "go4"
when
    String( this == "go4" )
    isContainedIn(thing, "Office"; )
then
    System.out.println(thing + " is in the Office" );
end
```

### DRL-03

- Source: Drools examples: banking
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/banking/Example6.drl
- Intent: Apply the earliest outstanding credit cashflow of an account to its balance, then remove it (so cashflows are processed in date order).
- Tags: same-type-multi, absence, self-join-inequality, correlation-by-key, enum-state, arithmetic, modify/insert/retract, multiple-actions, date-to-date

```
rule "Rule 06 - Credit"
    when
        $cashflow : AllocatedCashflow( $account : account,
                                       $date : date, $amount : amount,
                                        type==TypedCashflow.CREDIT )
        not AllocatedCashflow( account == $account, date < $date)
    then
        ...
        $account.setBalance($account.getBalance()+$amount);
        ...
        delete($cashflow);
end
```

### DRL-04

- Source: Drools examples: bus pass (JTMS)
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/buspass/jtms/BusPassJTMS.drl
- Intent: A child with recorded bad behaviour is denied the child bus pass they would otherwise hold, for as long as that remains true.
- Tags: join-3plus-types, exception/override, truth-maintenance, negation, correlation-by-key

```
rule BadBehaviour when
    p : Person()
    IsChild( person == p )
    BadBehaviour( person == p )
then
    System.out.println( "bad : " + p );
    insertLogical( new ChildBusPass( p ), "neg" );
end
```

### DRL-05

- Source: Drools documentation: rule engine (truth maintenance)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: A person under 18 is a child, for as long as they are under 18.
- Tags: comparison, truth-maintenance, backward-chaining/definition, modify/insert/retract

```
rule "Infer Child"
when
  $p : Person(age < 18)
then
  insertLogical(new IsChild($p));
end
```

### DRL-06

- Source: Drools examples: cash flow
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/cashflow/CashFlow.drl
- Intent: Each credit cashflow of an account dated inside the accounting period increases that account's balance.
- Tags: join-3plus-types, correlation-by-key, date-to-date, enum-state, arithmetic, modify/insert/retract

```
rule "Increase balance for AccountPeriod Credits"
when
   ap : AccountPeriod( )
   $acc : Account( )
   cf : CashFlow( type == CashFlowType.CREDIT,
             accountNo == $acc.accountNo,
             date >= ap.start && <= ap.end )
then
   $acc.balance = $acc.balance + cf.amount;
end
```

### DRL-07

- Source: Drools documentation: rule engine (fire alarm)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: When a room is on fire and its sprinkler is off, turn that room's sprinkler on.
- Tags: join-2-types, correlation-by-key, enum-state, modify/insert/retract

```
rule "When there is a fire turn on the sprinkler"
when
  Fire($room : room)
  $sprinkler : Sprinkler(room == $room, on == false)
then
  modify($sprinkler) { setOn(true) };
  ...
end
```

### DRL-08

- Source: Drools examples: fire (logical)
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/fire/logical/FireLogical.drl
- Intent: A sprinkler that is on in a room with no fire is turned off.
- Tags: absence, join-2-types, correlation-by-key, enum-state, modify/insert/retract

```
rule TurnSprinklerOff when
    s : Sprinkler( on == true )
    not Fire( room == s.room )
then
    modify( s ) { setOn( false ) }
    ...
end
```

### DRL-09

- Source: Drools documentation: rule engine (fire alarm)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: Raise a single alarm while at least one fire exists; cancel it when no fire remains.
- Tags: existence, absence, modify/insert/retract

```
rule "Raise the alarm when we have one or more fires"
when
    exists Fire()
then
    insert( new Alarm() );
    ...
end

rule "Cancel the alarm when all the fires have gone"
when
    not Fire()
    $alarm : Alarm()
then
    delete( $alarm );
    ...
end
```

### DRL-11

- Source: Drools examples: golfing puzzle
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/golfing/golf.drl
- Intent: Find four golfers (Fred, Joe, Bob, Tom) with pairwise different positions and trouser colours, where Joe is second, Bob wears plaid, Tom is not first or fourth and not in orange, and the golfer immediately right of Fred wears blue.
- Tags: same-type-multi, self-join-inequality, collection-membership, arithmetic, comparison

```
        $fred : Golfer( name == "Fred" )
        $joe : Golfer( name == "Joe",
                position == 2,
                position != $fred.position,
                color != $fred.color )
        $bob : Golfer( name == "Bob",
                position != $fred.position,
                position != $joe.position,
                color == "plaid",
                color != $fred.color,
                color != $joe.color )
        $tom : Golfer( name == "Tom",
                position != 1,
                position != 4,
                ...
                color != "orange",
                ... )
        Golfer( position == ( $fred.position + 1 ),
                      color == "blue",
                      this in ( $joe, $bob, $tom ) )
```

### DRL-12

- Source: Drools examples: honest politician
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/honestpolitician/HonestPolitician.drl
- Intent: There is hope exactly as long as at least one politician is honest; when there is no hope, announce it.
- Tags: existence, absence, truth-maintenance, priority/salience, enum-state

```
rule "We have an honest Politician"
    salience 10
    when
        exists( Politician( honest == true ) )
    then
        insertLogical( new Hope() );
end

rule "Hope is Dead"
    when
        not( Hope() )
    then
        System.out.println( "We are all Doomed!!! Democracy is Dead" );
end
```

### DRL-13

- Source: Drools examples: shopping
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/shopping/Shopping.drl
- Intent: A customer whose purchases total more than 100 gets a 10% discount, which lapses if the total drops back.
- Tags: sum/min/max/avg, join-3plus-types, correlation-by-key, comparison, truth-maintenance, modify/insert/retract, multiple-actions

```
rule "Apply 10% discount if total purchases is over 100"
    no-loop true
    dialect "java"
    when
        $c : Customer()
        $i : Double(doubleValue > 100) from accumulate (
                Purchase( customer == $c, $price : product.price ),
                sum( $price )
        )
    then
        $c.setDiscount( 10 );
        insertLogical( new Discount( $c, 10 ) );
        ...
end
```

### DRL-14

- Source: Drools examples: shopping
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/shopping/Shopping.drl
- Intent: A customer with no discount record has their discount set to zero.
- Tags: absence, join-2-types, correlation-by-key, default-value, modify/insert/retract

```
rule "Discount removed notification"
    when
        $c : Customer()
        not Discount( customer == $c )
    then
        $c.discount = 0;
        ...
end
```

### DRL-15

- Source: Drools examples: state machine with salience
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/state/salience/StateExampleUsingSalience.drl
- Intent: Once state B is finished and C has not run, finish C, and do so before the competing rule that finishes D.
- Tags: same-type-multi, enum-state, priority/salience, modify/insert/retract

```
rule "B to C"
    salience 10
    when
        State(name == "B", state == State.FINISHED )
        c : State(name == "C", state == State.NOTRUN )
    then
        System.out.println(c.getName() + " finished" );
        c.setState( State.FINISHED );
end
```

### DRL-16

- Source: Drools examples: trouble ticket
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/troubleticket/TroubleTicket.drl
- Intent: A new ticket from a Silver customer is escalated if it is still new after three seconds.
- Tags: join-2-types, correlation-by-key, enum-state, absence-in-window/timeout, modify/insert/retract

```
rule "Silver Priority"
    duration 3000
    when
        customer : Customer( subscription == "Silver" )
        ticket : Ticket( customer == customer, status == "New" )
    then
        modify( ticket ) { setStatus( "Escalate" ) };
end
```

### DRL-17

- Source: Drools examples: trouble ticket with DSL (business-readable layer)
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/troubleticketWithDSL/TroubleTicketWithDSL.dslr
- Intent: Same as DRL-16 for Gold customers after one second, written through a sentence template that hides the customer-ticket join.
- Tags: join-2-types, correlation-by-key, enum-state, absence-in-window/timeout, modify/insert/retract

```
rule "Gold Priority"
    duration 1000
    when
        There is a "Gold" customer with a ticket status of "New"
    then
        Escalate the ticket
end

# ticketing.dsl
[condition][]There is a "{subscription}" customer with a ticket status of "{status}"=customer : Customer(subscription == "{subscription}") ticket : Ticket( customer == customer, status == "{status}")
[consequence][]Escalate the ticket=ticket.setStatus("Escalate");update(ticket);
```

### DRL-18

- Source: Drools examples: Fibonacci
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/fibonacci/Fibonacci.drl
- Intent: When two consecutive Fibonacci entries are known and the next one is not, set the next to their sum.
- Tags: same-type-multi, arithmetic, recursion, modify/insert/retract, null-check

```
rule Calculate
    when
        f1 : Fibonacci( s1 : sequence, value != -1 )
        f2 : Fibonacci( sequence == (s1 + 1 ), value != -1 )
        f3 : Fibonacci( s3 : sequence == (f2.sequence + 1 ), value == -1 )
    then
        modify ( f3 ) { value = f1.value + f2.value };
        ...
end
```

### DRL-19

- Source: Drools examples: Fibonacci
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/fibonacci/Fibonacci.drl
- Intent: While an entry is uncomputed and the first entry does not exist yet, create the preceding entry.
- Tags: same-type-multi, absence, recursion, priority/salience, arithmetic, modify/insert/retract

```
rule Recurse
    salience 10
    when
        f : Fibonacci ( value == -1 )
        not ( Fibonacci ( sequence == 1 ) )
    then
        insert( new Fibonacci( f.sequence - 1 ) );
        ...
end
```

### DRL-20

- Source: Drools examples: birds fly (defeasible logic)
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/birdsfly/fly.drl
- Intent: Birds fly, unless they are penguins, unless the penguin has a rocket.
- Tags: exception/override, truth-maintenance, join-2-types, enum-state, negation

```
rule AllBirdsFly @Defeasible when
    b : Bird()
then
    insertLogical( new Fly( b ) );
end

rule PenguinsDontFly @Defeasible @Defeats( "AllBirdsFly" ) when
    b : Bird( species == "Penguin" )
then
    insertLogical( new Fly( b ), "neg" );
end

rule PenguinsWithRocketsFly @Defeasible @Defeats( "PenguinsDontFly" ) when
    b : Bird( species == "Penguin" )
    Rocket( bird == b )
then
    insertLogical( new Fly( b ) );
end
```

### DRL-21

- Source: Drools examples: text adventure queries
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/games/adventures/Queries.drl
- Intent: Two rooms are connected by a door if the door joins them in either direction.
- Tags: backward-chaining/definition, same-type-multi, join-2-types

```
query connect( Door d, Room x, Room y )
    d := Door(id, name, x, y;)
    or
    d := Door(id, name, y, x;)
end
```

### DRL-22

- Source: Drools examples: text adventure queries
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/games/adventures/Queries.drl
- Intent: The things a character can see are all things located in the character's room, other than the character.
- Tags: backward-chaining/definition, filtered-aggregate, same-type-multi, self-join-inequality, join-2-types

```
query things(Character character, List things)
    character := Character()
    Location( character, room; )
    things := List() from acc( Location(thing, room; thing != character),
                                collectList( thing ) )
end
```

### DRL-23

- Source: Drools examples: pet store
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/petstore/PetStore.drl
- Intent: If the order includes a gold fish but neither fish food nor a fish-food sample, add a free fish-food sample to the order.
- Tags: absence, existence, join-3plus-types, same-type-multi, modify/insert/retract, multiple-actions

```
rule "Free Fish Food Sample"
    agenda-group "evaluate"
    dialect "mvel"
    when
        $order : Order()
        not ( $p : Product( name == "Fish Food") && Purchase( product == $p ) )
        not ( $p : Product( name == "Fish Food Sample") && Purchase( product == $p ) )
        exists ( $p : Product( name == "Gold Fish") && Purchase( product == $p ) )
        $fishFoodSample : Product( name == "Fish Food Sample" );
    then
        ...
        purchase = new Purchase($order, $fishFoodSample);
        insert( purchase );
        $order.addItem( purchase );
end
```

### DRL-24

- Source: Drools examples: pet store
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/petstore/PetStore.drl
- Intent: If more than five gold fish have been bought and no tank, suggest a fish tank.
- Tags: count, filtered-aggregate, absence, join-3plus-types, comparison

```
rule "Suggest Tank"
    when
        $order : Order()
        not ( $p : Product( name == "Fish Tank") && Purchase( product == $p ) )
        ArrayList( $total : size > 5 ) from collect( Purchase( product.name == "Gold Fish" ) )
        $fishTank : Product( name == "Fish Tank" )
    then
        requireTank(frame, kcontext.getKieRuntime(), $order, $fishTank, $total);
end
```

### DRL-25

- Source: Drools examples: pet store
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/petstore/PetStore.drl
- Intent: Orders with a gross total from 10 up to (not including) 20 get 5% off.
- Tags: comparison, arithmetic, modify/insert/retract

```
rule "Apply 5% Discount"
    agenda-group "checkout"
    when
        $order : Order( grossTotal >= 10 && < 20 )
    then
        $order.discountedTotal = $order.grossTotal * 0.95;
        ...
end
```

### DRL-26

- Source: Drools examples: Sudoku
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/sudoku/sudoku.drl
- Intent: If, within some row/column/square, a digit is still possible for exactly one cell, set that cell to the digit.
- Tags: same-type-multi, absence, self-join-inequality, collection-membership, join-3plus-types, modify/insert/retract

```
rule "hidden single"
when
    not Setting()
    not Cell( freeCount == 1 )
    $i: Integer()
    $c: Cell( $rn: rowNo, $cn: colNo, freeCount > 1, free contains $i )
    $cg: CellGroup( cells contains $c )
    not ( Cell( this != $c, free contains $i ) from $cg.getCells() )
then
    ...
    insert( new Setting( $rn, $cn, $i ) );
end
```

### DRL-27

- Source: Drools examples: Sudoku
- URL: https://github.com/kiegroup/drools/blob/7.x/drools-examples/src/main/resources/org/drools/examples/sudoku/sudoku.drl
- Intent: If two different cells in the same group have the same two candidate digits, remove those digits from every third cell of that group.
- Tags: same-type-multi, self-join-inequality, collection-membership, join-3plus-types, correlation-by-key, modify/insert/retract

```
    $c1: Cell( freeCount == 2, $f1: free, $r1: cellRow, $rn1: rowNo, $cn1: colNo, $b1: cellSqr )
    $cg: CellGroup( freeCount > 2, cells contains $c1 )
    $c2: Cell( this != $c1, free == $f1 ) from $cg.cells
    Integer( $v: intValue ) from $c1.getFree()
    $c3: Cell( this != $c1 && != $c2, freeCount > 1, free contains $v ) from $cg.cells
then
    ...
    modify( $c3 ){ blockValue( $v ) }
```

### DRL-28

- Source: Drools documentation: DRL language reference (forall)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: True when every full-time employee has a red badge.
- Tags: universal, enum-state

```
rule "All full-time employees have red ID badges"
  when
    forall( $emp : /employees[ type == "fulltime" ]
                   /employees[ this == $emp, badgeColor = "red" ] )
  then
    // True, all full-time employees have red ID badges.
end
```

### DRL-29

- Source: Drools documentation: DRL language reference (forall)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: True when every employee has both a health-care and a dental-care record.
- Tags: universal, join-3plus-types, correlation-by-key, existence

```
rule "All employees have health and dental care programs"
  when
    forall( $emp : /employees
            /healthCare[ employee == $emp ]
            /dentalCare[ employee == $emp ]
          )
  then
    // True, all employees have health and dental care.
end
```

### DRL-30

- Source: Drools documentation: DRL language reference (accumulate)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: Raise an alarm for a sensor whose readings have a minimum below 20 and an average above 70.
- Tags: sum/min/max/avg, join-2-types, correlation-by-key, comparison

```
rule "Raise alarm"
  when
    s : /sensors
    accumulate( /readings( sensor == $s, $temp : temperature );
                $min : min( $temp ),
                $max : max( $temp ),
                $avg : average( $temp );
                $min < 20, $avg > 70 )
  then
    // Raise the alarm.
end
```

### DRL-31

- Source: Drools documentation: DRL language reference (accumulate)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: For each order, compute the average over its items of one minus cost divided by price.
- Tags: sum/min/max/avg, arithmetic, join-2-types, correlation-by-key

```
rule "Average profit"
  when
    $order : /orders
    accumulate( /orderItems( order == $order, $cost : cost, $price : price );
                $avgProfit : average( 1 - $cost / $price ) )
  then
    // Average profit for `$order` is `$avgProfit`.
end
```

### DRL-32

- Source: Drools documentation: DRL language reference (collect)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: Raise the priority of a system that has three or more pending alarms.
- Tags: count, filtered-aggregate, join-2-types, correlation-by-key, enum-state

```
rule "Raise priority when system has more than three pending alarms"
  when
    $system : System()
    $alarms : List( size >= 3 )
              from collect( Alarm( system == $system, status == 'pending' ) )
  then
    // Raise priority because `$system` has three or more `$alarms` pending.
end
```

### DRL-33

- Source: Drools documentation: DRL language reference
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: Reject (and remove) a loan application whose applicant has a bankruptcy after 1990 or one owing more than 100000.
- Tags: existence, join-2-types, correlation-by-key, comparison, priority/salience, multiple-actions, modify/insert/retract

```
rule "Bankruptcy history"
	salience 10
	when
    $a : /loanApplications[ applicantName: applicant ]
    exists (/bankruptcies[ name == applicantName, yearOfOccurrence > 1990 || amountOwed > 100000 ])
	then
		$a.setApproved( false );
		$a.setExplanation( "has been bankrupt" );
		loanApplications.remove( $a );
end
```

### DRL-34

- Source: Drools documentation: DSL (business-readable sentences)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html
- Intent: There is a person named Bob, and there is a person aged at least 30 living in Utah (the DSL expansion yields two independent person patterns, not one).
- Tags: same-type-multi, comparison, existence, string-op

```
[when]There is a person with name of "{name}"=Person(name=="{name}")
[when]Person is at least {age} years old and lives in "{location}"=
      Person(age >= {age}, location=="{location}")
[when]And = and

There is a person with name of "Bob" And Person is at least 30 years old and lives in "Utah"
   ==> Person(name="Bob") and Person(age >= 30, location="Utah")
```

### DRL-35

- Source: Drools documentation: CEP (negative pattern with delay)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: If a fire is detected and no sprinkler activation follows within ten seconds, sound the alarm.
- Tags: absence-in-window/timeout, sequence, join-2-types, temporal-window

```
rule "Sound the alarm"
when
  $f : FireDetected()
  not(SprinklerActivated(this after[0s,10s] $f))
then
  // Sound the alarm.
end
```

### DRL-36

- Source: Drools documentation: CEP (heartbeat)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: If a heartbeat is not followed by another heartbeat within ten seconds, sound the alarm.
- Tags: absence-in-window/timeout, same-type-multi, self-join-inequality, sequence, temporal-window, every/re-arming

```
rule "Sound the alarm"
when
  $h: Heartbeat() from entry-point "MonitoringStream"
  not(Heartbeat(this != $h, this after[0s,10s] $h) from entry-point "MonitoringStream")
then
  // Sound the alarm.
end
```

### DRL-37

- Source: Drools documentation: CEP (entry points)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: Authorise an ATM withdrawal request when the matching account's balance exceeds the requested amount.
- Tags: join-2-types, correlation-by-key, comparison

```
rule "Authorize withdrawal"
when
  WithdrawRequest($ai : accountId, $am : amount) from entry-point "ATM Stream"
  CheckingAccount(accountId == $ai, balance > $am)
then
  // Authorize withdrawal.
end
```

### DRL-38

- Source: Drools documentation: CEP (sliding window)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: Sound the alarm when the average sensor temperature over the last ten minutes exceeds the configured threshold.
- Tags: sum/min/max/avg, temporal-window, join-2-types, comparison

```
rule "Sound the alarm if temperature rises above threshold"
when
  TemperatureThreshold($max : max)
  Number(doubleValue > $max) from accumulate(
    SensorReading($temp : temperature) over window:time(10m),
    average($temp))
then
  // Sound the alarm.
end
```

### DRL-39

- Source: Drools documentation: CEP (temporal correlation)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html
- Intent: A buy order acknowledged (same id) within ten seconds triggers an action.
- Tags: sequence, temporal-window, join-2-types, correlation-by-key

```
rule "Correlate orders"
when
  $bo : BuyOrder($id : id)
  $ae : AckOrder(id == $id, this after[0,10s] $bo)
then
  // Perform an action.
end
```

### ESP-01

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Per customer, total the prices of service-order/product-order pairs where the product order follows the service order within one minute, over the last two hours, for certain order names.
- Tags: sequence, temporal-window, join-2-types, correlation-by-key, sum/min/max/avg, collection-membership, every/re-arming, arithmetic

```
select a.custId, sum(a.price + b.price)
from pattern [every a=ServiceOrder ->
    b=ProductOrder(custId = a.custId) where timer:within(1 min)]#time(2 hour)
where a.name in ('Repair', b.name)
```

### ESP-02

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Every RFID reading that is later followed by another reading of the same asset.
- Tags: sequence, same-type-multi, correlation-by-key, every/re-arming

```
every e1=RfidEvent -> e2=RfidEvent(assetId=e1.assetId)
```

### ESP-03

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: For every A, a B with the same id and then a C with the same id, all within one hour of the A.
- Tags: sequence, join-3plus-types, correlation-by-key, temporal-window, every/re-arming

```
every a=A -> (B(id=a.id) -> C(id=a.id)) where timer:within(1 hour)
```

### ESP-04

- Source: Esper EPL reference: event patterns (sensor example)
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Three readings above 50 from the same sensor, uninterrupted by a reading of 50 or below from that sensor, within 90 seconds of the first.
- Tags: sequence, repetition, same-type-multi, correlation-by-key, temporal-window, absence, comparison, every/re-arming

```
every sample=Sample(temp > 50) ->
( (Sample(sensor=sample.sensor, temp > 50) and not Sample(sensor=sample.sensor, temp <= 50))
  ->
  (Sample(sensor=sample.sensor, temp > 50) and not Sample(sensor=sample.sensor, temp <= 50))
 ) where timer:within(90 seconds))
```

### ESP-05

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Report each ten-second interval in which no A event occurred.
- Tags: absence-in-window/timeout, every/re-arming, temporal-window

```
every (timer:interval(10 sec) and not A)
```

### ESP-06

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Any two error status events that happen within ten seconds of each other.
- Tags: sequence, same-type-multi, temporal-window, enum-state, every/re-arming, repetition

```
every (StatusEvent(status='ERROR') -> StatusEvent(status='ERROR') where timer:within (10 sec))
```

### ESP-07

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Every A that is not followed by a B within five minutes.
- Tags: absence-in-window/timeout, sequence, join-2-types, every/re-arming

```
every A -> (timer:interval(5 min) and not B)
```

### ESP-08

- Source: Esper EPL reference: event patterns
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html
- Intent: Every A followed by a B with no further A in between (a newer A supersedes the older one).
- Tags: sequence, absence, same-type-multi, join-2-types, every/re-arming

```
every a=A -> (b=B and not A)
```

### ESP-09

- Source: Esper solution patterns
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: At least five events within the last three minutes.
- Tags: count, temporal-window, repetition, comparison

```
select count(*) from MyEvent#time(3 min) having count(*) >= 5
```

### ESP-10

- Source: Esper solution patterns
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Per source address, ten events on the listed ports in the last ten minutes of which at least four are on the high ports.
- Tags: count, filtered-aggregate, temporal-window, collection-membership, correlation-by-key, same-type-multi

```
select * from MyEvent(port IN (80, 81, 82, 9000, 9001, 9002)).win:time(10 minutes)
group by ip_src
having count(*) = 10 and count(*, port IN (9000, 9001, 9002)) >= 4
```

### ESP-11

- Source: Esper solution patterns
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: A fraud warning and a withdrawal on the same account within 30 seconds of each other, in either order.
- Tags: join-2-types, correlation-by-key, temporal-window

```
select fraud.accountNumber as accntNum, withdraw.amount as amount
from FraudWarningEvent#time(30 sec) as fraud,
     WithdrawalEvent#time(30 sec) as withdraw
where fraud.accountNumber = withdraw.accountNumber
```

### ESP-12

- Source: Esper solution patterns
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Three trades by three different users (from a watch list) in the same currency pair and direction within ten minutes.
- Tags: same-type-multi, self-join-inequality, correlation-by-key, sequence, temporal-window, collection-membership, every/re-arming

```
every trade1=Trade(userId in ('U1000','U1001','U1002') ) ->
  (trade2=Trade(userId in ('U1000','U1001','U1002') and
     userId != trade1.userId and ccypair = trade1.ccypair
     and direction = trade1.direction) ->
   trade3=Trade(userId in ('U1000','U1001','U1002') and
     userId not in (trade1.userId, trade2.userId) and
     ccypair = trade1.ccypair and direction = trade1.direction))
  ) where timer:within(10 min)
```

### ESP-13

- Source: Esper solution patterns (match_recognize)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Three consecutive events (with event code 1) that all carry the same timestamp value, whatever it is.
- Tags: sequence, repetition, same-type-multi, correlation-by-key

```
select * from Event(myeventcode=1)
match_recognize (
  measures A as a, B as b
  pattern (A B{2} )
  define
    B as B.mytimestamp = A.mytimestamp
)
```

### ESP-14

- Source: Esper solution patterns (match_recognize)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: At least two GE ticks immediately followed by two YHOO ticks, all within two seconds.
- Tags: sequence, repetition, temporal-window, same-type-multi

```
select * from StockTick#time(2) match_recognize (
   measures g as g, y as y
   pattern (g{2,} y{2})
   define
       g as g.symbol = 'GE',
       y as y.symbol = 'YHOO'
);
```

### ESP-15

- Source: Esper solution patterns (absence)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: For each host, keep alerting every ten seconds for as long as no further message arrives from that host.
- Tags: absence-in-window/timeout, same-type-multi, correlation-by-key, every/re-arming, sequence

```
select * from pattern [every a=Message -> every (timer:interval(10 sec) and not Message(hostname=a.hostname))]
```

### ESP-16

- Source: Esper solution patterns (absence or late arrival)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: After a Down event, report either that no Up for the same equipment arrived within a minute, or that the Up arrived late (30 seconds or more after the Down).
- Tags: absence-in-window/timeout, sequence, same-type-multi, correlation-by-key, temporal-window, every/re-arming

```
select * from pattern [
  every down=MyEvent(text='down') ->
  (
    (timer:interval(1 min) and not up=MyEvent(text='Up', equipmentId=down.equipmentId))
      or
    ( (timer:interval(30 sec) and not MyEvent(text='Up', equipmentId=down.equipmentId))
        ->
      up=MyEvent(text='Up', equipmentId=down.equipmentId) where timer:within(30 seconds)
    )
  )]
```

### ESP-17

- Source: Esper solution patterns (missing correlated event)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: A withdrawal with no login event for the same account within 60 seconds.
- Tags: absence-in-window/timeout, join-2-types, correlation-by-key, null-check, temporal-window

```
select withdraw.accountNumber as accntNum, withdraw.amount as amount
from WithdrawalEvent#time(60 sec) as withdraw
     left outer join
     LoginEvent#time(60 sec) as login
on login.accountNumber = withdraw.accountNumber
where login.accountNumber is null
```

### ESP-18

- Source: Esper solution patterns (parent/child suppression)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Report a port status event only if its parent device did not go down within a few seconds before or after it.
- Tags: same-type-multi, absence-in-window/timeout, correlation-by-key, exception/override, temporal-window, null-check

```
select * from pattern [every ine=StatusEvent -> timer:interval(2 sec)] as dse
    unidirectional left outer join
  StatusEvent(status="down")#time(4 sec) as wsde
    on dse.ine.parent=wsde.id
  where dse.ine.status="up" or wsde.id is null
```

### ESP-19

- Source: Esper solution patterns (threshold held)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: A heart rate above 160 that stays above 160 for five minutes.
- Tags: absence-in-window/timeout, sequence, same-type-multi, comparison, every/re-arming, temporal-window

```
select * from pattern[ every (HeartRate(heartrate>160)
  -> (timer:interval(5 min) and not HeartRate(heartrate<=160)))]
```

### ESP-20

- Source: Esper solution patterns (trailing stop)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Trigger when the price falls to the stop level, which trails 100 below the highest price seen so far but never below 600 (quoted exactly as published; the parenthesisation on the page is unbalanced).
- Tags: sum/min/max/avg, arithmetic, same-type-multi, comparison

```
select * from Quote(symbol='GOOGL')
where price <= max(select max(lastPx) as lastPx from Quote(symbol='GOOG')) - 100, 600)
```

### ESP-21

- Source: Esper EPL reference: match_recognize
- URL: https://esper.espertech.com/release-8.9.0/reference-esper/html/match-recognize.html
- Intent: Two consecutive readings from the same device whose temperatures differ by ten or more.
- Tags: sequence, same-type-multi, correlation-by-key, arithmetic, comparison

```
select * from TemperatureSensorEvent
match_recognize (
  partition by device
  measures A.id as a_id, B.id as b_id, A.temp as a_temp, B.temp as b_temp
  pattern (A B)
  define
    B as Math.abs(B.temp - A.temp) >= 10
)
```

### ESP-22

- Source: Esper solution patterns (port scan; prose requirement)
- URL: https://www.espertech.com/esper/solution-patterns/
- Intent: Detect a port scan (20+ distinct ports for one source/destination pair in 30 seconds), then report every minute until the count drops below 10 or 12 hours pass, and only re-arm after it has dropped.
- Tags: count, temporal-window, correlation-by-key, enum-state, every/re-arming, absence-in-window/timeout, same-type-multi

```
A port scan situation starts when for 30 seconds there are 20 or more events unique by port for a given combination of {src, dst}. ... After the port scan situation has been detected, there are additional output events that should occur every minute, on the minute.
When the count falls below 10, send one last count and {type='DONE'} and stop sending the current count.
When the count stays over 10 for 12 hours, send one last count with {type='EXPIRED'} then stop sending a count.
Only detect the situation again for that {src, dst} when the count drops below 10.
```

### SID-01

- Source: Siddhi query guide: patterns
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: Alert when a room's temperature rises by five degrees or more within ten minutes.
- Tags: sequence, same-type-multi, correlation-by-key, temporal-window, arithmetic, every/re-arming

```
from every( e1=TempStream ) -> e2=TempStream[ e1.roomNo == roomNo and (e1.temp + 5) <= temp ]
    within 10 min
select e1.roomNo, e1.temp as initialTemp, e2.temp as finalTemp
insert into AlertStream;
```

### SID-02

- Source: Siddhi query guide: patterns (event collection)
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: Between two regulator events for the same room, take the first and last temperature readings and output their difference.
- Tags: sequence, repetition, same-type-multi, join-2-types, correlation-by-key, arithmetic, every/re-arming

```
from every e1=RegulatorStream -> e2=TempStream[e1.roomNo==roomNo]<1:>
      -> e3=RegulatorStream[e1.roomNo==roomNo]
select e1.roomNo, e2[0].temp - e2[last].temp as tempDiff
insert into TempDiffStream;
```

### SID-03

- Source: Siddhi query guide: patterns (logical or)
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: If the room key is removed after the regulator was switched on and before it is switched off, send a stop command to the regulator.
- Tags: sequence, join-2-types, same-type-multi, correlation-by-key, null-check, else-branch, enum-state, every/re-arming

```
from every e1=RegulatorStateChangeStream[ action == 'on' ]
     -> e2=RoomKeyStream[ e1.roomNo == roomNo and action == 'removed' ]
        or e3=RegulatorStateChangeStream[ e1.roomNo == roomNo and action == 'off']
select e1.roomNo, ifThenElse( e2 is null, 'none', 'stop' ) as action
having action != 'none'
insert into RegulatorActionStream;
```

### SID-04

- Source: Siddhi query guide: patterns (logical not)
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: Alert if the regulator is switched off before the room temperature has reached 12 degrees.
- Tags: sequence, absence, join-2-types, same-type-multi, correlation-by-key, comparison, every/re-arming

```
from every e1=RegulatorStateChangeStream[action == 'start']
     -> not TempStream[e1.roomNo == roomNo and temp <= 12]
        and e2=RegulatorStateChangeStream[e1.roomNo == roomNo and action == 'off']
select e1.roomNo as roomNo
insert into AlertStream;
```

### SID-05

- Source: Siddhi query guide: patterns (absent for a period)
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: Alert if the room has not cooled to the set temperature within five minutes of the regulator starting.
- Tags: absence-in-window/timeout, sequence, join-2-types, correlation-by-key, comparison

```
from e1=RegulatorStateChangeStream[action == 'start']
     -> not TempStream[e1.roomNo == roomNo and temp <= e1.tempSet] for 5 min
select e1.roomNo as roomNo
insert into AlertStream;
```

### SID-06

- Source: Siddhi query guide: sequences
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: Detect a temperature peak: a run of non-decreasing consecutive readings followed by the first drop.
- Tags: sequence, repetition, same-type-multi, self-join-inequality, null-check, every/re-arming

```
from every e1=TempStream,
     e2=TempStream[ifThenElse(e2[last].temp is null, e1.temp <= temp, e2[last].temp <= temp)]+,
     e3=TempStream[e2[last].temp > temp]
select e1.temp as initialTemp, e2[last].temp as peekTemp, e3.temp as firstDropTemp
insert into PeekTempStream ;
```

### SID-07

- Source: Siddhi query guide: sequences (logical and)
- URL: https://siddhi.io/en/v5.1/docs/query-guide/
- Intent: A regulator switching on immediately followed by both a temperature-sensor and a humidity-sensor event, in either order.
- Tags: sequence, join-3plus-types, enum-state, every/re-arming

```
from every e1=RegulatorStream[isOn == true], e2=TempStream and e3=HumidStream
select e2.isActive as tempSensorActive, e3.isActive as humidSensorActive
insert into StateNotificationStream;
```

### FLK-01

- Source: Apache Flink CEP documentation
- URL: https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/libs/cep/
- Intent: Accept a further event into the run only if its name starts with "foo" and the running total price of the run, including it, stays below 5.
- Tags: repetition, sum/min/max/avg, string-op, same-type-multi, sequence, comparison

```
middle.oneOrMore()
    .subtype(SubEvent.class)
    .where(new IterativeCondition<SubEvent>() {
        public boolean filter(SubEvent value, Context<SubEvent> ctx) throws Exception {
            if (!value.getName().startsWith("foo")) {
                return false;
            }
            double sum = value.getPrice();
            for (Event event : ctx.getEventsForPattern("middle")) {
                sum += event.getPrice();
            }
            return Double.compare(sum, 5.0) < 0;
        }
    });
```

### FLK-02

- Source: Apache Flink CEP documentation
- URL: https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/libs/cep/
- Intent: An "a" event that is not followed by a "b" event within ten seconds.
- Tags: absence-in-window/timeout, sequence, temporal-window

```
Pattern.<Event>begin("start")
    .next("middle")
    .where(SimpleCondition.of(value -> value.getName().equals("a")))
    .notFollowedBy("end")
    .where(SimpleCondition.of(value -> value.getName().equals("b")))
    .within(Time.seconds(10));
```

### FLK-03

- Source: Apache Flink: fraud detection walkthrough (prose rule)
- URL: https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/try-flink/datastream/
- Intent: Alert on any account with a transaction under $1 immediately followed, within a minute, by one over $500.
- Tags: sequence, same-type-multi, correlation-by-key, temporal-window, comparison

```
the fraud detector should output an alert for any account that makes a small transaction immediately followed by a large one. Where small is anything less than $1.00 and large is more than $500.
... suppose you wanted to set a 1-minute timeout to your fraud detector; i.e., in the previous example transactions 3 and 4 would only be considered fraud if they occurred within 1 minute of each other.
```

### SBVR-01

- Source: SBVR 1.2 Annex G (EU-Rent), SBVR Structured English
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: Every driver authorised for a rental must be qualified.
- Tags: universal, join-2-types, enum-state

```
It is obligatory that each driver who is authorized for a rental is qualified.
```

### SBVR-02

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: A rental dropped off at a branch other than its agreed return branch incurs a location penalty.
- Tags: same-type-multi, self-join-inequality, join-2-types, negation

```
It is obligatory that a rental incurs a location penalty charge if the drop-off branch of the rental is not the return branch of the rental.
```

### SBVR-04

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: No rental may last more than 90 rental days.
- Tags: comparison, negation, date-arithmetic

```
It is prohibited that the duration of each rental period is more than 90 rental days.
    Synonymous Statement:    No rental period may have a duration that is more than 90 rental days.
```

### SBVR-05

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: A rental may be open only when an estimated price for it has been provisionally charged to a credit card held in the name of that rental's renter.
- Tags: join-3plus-types, correlation-by-key, existence, enum-state

```
It is permitted that a rental is open only if an estimated rental price of the rental is provisionally charged to a credit card that is in the name of the renter who is responsible for the rental.
```

### SBVR-06

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: A rental must not be open while any of its authorised drivers is barred.
- Tags: join-2-types, existence, universal, negation, enum-state

```
It is prohibited that a rental is open if a driver who is authorized for the rental is barred.
     Synonymous Statement:    It is permitted that a rental is open only if each driver who is authorized for the rental is not barred.
     Synonymous Statement:    No open rental may authorize a driver who is barred.
```

### SBVR-07

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: The car moved in a car movement must belong to the car group that the movement specifies.
- Tags: join-3plus-types, correlation-by-key, collection-membership

```
It is obligatory that the moved car that is included in a car movement is included in the car group that is claimed by the car movement.
```

### SBVR-08

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: For an inward international car movement, the country of the receiving branch's site must be the country where the moved car is registered.
- Tags: join-3plus-types, correlation-by-key, universal

```
It is obligatory that the country that contains the EU-Rent site that is location of the receiving branch of each inward international car movement is the country of registration of the moved car of the car movement.
```

### SBVR-09

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: A rental car's odometer must not exceed its service mileage by more than 500 miles.
- Tags: comparison, arithmetic, negation

```
It is obligatory that the odometer reading of a rental car is not greater than (the service mileage of the rental car + 500 miles).
```

### SBVR-10

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: Two different rentals of the same renter must not have overlapping rental periods.
- Tags: same-type-multi, self-join-inequality, correlation-by-key, date-to-date, negation, join-2-types

```
If the renter who is responsible for some rental1 is responsible for another rental2 then it is obligatory that the rental period of rental1 does not overlap the rental period of rental2.
    Synonymous Statement:    A renter who is responsible for some rental1 must not be responsible for another rental2 that overlaps the rental period of rental1.
```

### SBVR-11

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: The renter of one rental may also be an additional driver on a different rental.
- Tags: same-type-multi, self-join-inequality, join-2-types, correlation-by-key

```
It is permitted that the renter who is responsible for a rental1 is an additional driver who is authorized for another rental2.
```

### SBVR-12

- Source: SBVR 1.2 (main specification example)
- URL: https://www.omg.org/spec/SBVR/1.2/PDF/changebar
- Intent: A rental may have no more than three additional drivers.
- Tags: count, join-2-types, comparison

```
It is obligatory that each rental has at most three additional drivers.
```

### SBVR-13

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: When a rental's renter asks for a price conversion, the rental price must be converted into the requested currency.
- Tags: join-3plus-types, correlation-by-key, modify/insert/retract

```
If the renter who is responsible for a rental requests a price conversion for the rental then it is obligatory that the rental price of the rental is converted to the currency of the price conversion.
```

### SBVR-14

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: At drop-off of an inward international movement, the local area managing the receiving branch becomes the owner of the moved car if it did not already own it.
- Tags: join-3plus-types, correlation-by-key, negation, modify/insert/retract, date-to-date

```
If the local area that manages the receiving branch of an inward international car movement does not own the moved car that is included in the car movement then the local area becomes the rental car owner of the moved car at the drop-off date-time of the car movement.
```

### SBVR-15

- Source: SBVR 1.2 Annex G (EU-Rent)
- URL: https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf
- Intent: Every operating company must have at least one insurer.
- Tags: universal, existence, join-2-types

```
It is obligatory that each operating company has at least one insurer.
```

### RS-01

- Source: RuleSpeak sentence forms (Ross)
- URL: https://www.brcommunity.com/articles.php?id=b472
- Intent: Shipments worth more than $500 must be insured.
- Tags: comparison

```
A shipment must be insured if the value of the shipment is greater than $500.
```

### RS-02

- Source: RuleSpeak sentence forms (Ross)
- URL: https://www.brcommunity.com/articles.php?id=b472
- Intent: Shipment fees can be waived only on orders from in-state customers.
- Tags: join-3plus-types, correlation-by-key, exception/override, enum-state

```
A shipment fee may be waived only for an order placed by an in-state customer.
```

### RS-03

- Source: RuleSpeak sentence forms (Ross)
- URL: https://www.brcommunity.com/articles.php?id=b472
- Intent: An item can be returned only when a proof of purchase accompanies it.
- Tags: existence, join-2-types

```
An item may be returned only if some proof of purchase is provided.
```

### RS-05

- Source: RuleSpeak: disambiguation article (Ross)
- URL: https://www.brcommunity.com/articles.php?id=c134
- Intent: Do not ship an order when the ordering customer's account balance exceeds that customer's credit authorisation.
- Tags: join-3plus-types, correlation-by-key, comparison, negation

```
An order must not be shipped if the outstanding balance of the account held by the customer that places the order exceeds the credit authorization of the customer.
```

### RS-07

- Source: RuleSpeak Q&A on if-then (Ross)
- URL: https://www.brcommunity.com/articles.php?id=b588
- Intent: Charge a late-return penalty when the car comes back more than an hour late.
- Tags: comparison, date-arithmetic, date-to-date, join-2-types

```
A late-return penalty must be charged for a car rental if the rental car is returned over one hour late.
```

### RS-08

- Source: RuleSpeak sentence forms (Ross)
- URL: https://www.brcommunity.com/articles.php?id=b472
- Intent: At the moment a student registers for a semester, the enrolment fee owed for that semester is $5,065.
- Tags: join-3plus-types, default-value, correlation-by-key

```
The total enrollment fee amount owed by a student for a semester must be $5,065 when the student registers for that semester.
```

### DMN-01

- Source: FEEL (Camunda language guide): list expressions
- URL: https://docs.camunda.io/docs/components/modeler/feel/language-guide/feel-list-expressions/
- Intent: Whether some / every pairing of an element from the first list with one from the second has the first smaller than the second.
- Tags: existence, universal, same-type-multi, self-join-inequality, comparison

```
some x in [1,2], y in [2,3] satisfies x < y
// true
every x in [1,2], y in [2,3] satisfies x < y
// false
```

### DMN-03

- Source: Drools DMN documentation: flight rebooking model (FEEL)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html
- Intent: The passengers to rebook are those whose flight number is among the cancelled flights.
- Tags: join-2-types, correlation-by-key, collection-membership, filtered-aggregate, enum-state, backward-chaining/definition

```
Flight List[ Status = "cancelled" ].Flight Number
Passenger List[ list contains( Cancelled Flights, Flight Number ) ]
```

### DMN-04

- Source: Drools DMN documentation: flight rebooking model (FEEL)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html
- Intent: A flight has capacity if its capacity exceeds the number of passengers already rebooked onto it.
- Tags: count, filtered-aggregate, join-2-types, correlation-by-key, comparison, backward-chaining/definition

```
flight.Capacity > count( rebooked list[ Flight Number = flight.Flight Number ] )
```

### DMN-05

- Source: Drools DMN documentation: flight rebooking model (FEEL)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html
- Intent: The replacement flight is the first scheduled flight on the same route that departs after the original flight and still has capacity.
- Tags: same-type-multi, self-join-inequality, correlation-by-key, date-to-date, enum-state, filtered-aggregate, backward-chaining/definition

```
Flights[ From = Original Flight.From and To = Original Flight.To and Departure > Original Flight.Departure and Status = "scheduled" and has capacity( item, Reassigned Passengers List ) ][1]
```

### DMN-06

- Source: Drools DMN documentation: flight rebooking model (decision table 'passenger priority')
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html
- Intent: Passenger 1 outranks passenger 2 if they have a higher status, or the same status and at least as many miles; otherwise not (table reconstructed from the XML cell texts on the page).
- Tags: decision-table, same-type-multi, self-join-inequality, enum-state, comparison, default-value, collection-membership

```
inputs:  Passenger1.Status | Passenger2.Status | Passenger1.Miles        -> output
         "gold"            | "gold"            | >= Passenger2.Miles      -> true
         "gold"            | "silver","bronze" | -                        -> true
         "silver"          | "silver"          | >= Passenger2.Miles      -> true
         "silver"          | "bronze"          | -                        -> true
         "bronze"          | "bronze"          | >= Passenger2.Miles      -> true
         (default output: false)
```

### DMN-07

- Source: Drools DMN documentation: flight rebooking model (FEEL, recursive function)
- URL: https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html
- Intent: Keep reassigning the next waiting passenger until the waiting list is empty, then return the list of reassigned passengers.
- Tags: recursion, count, else-branch, backward-chaining/definition

```
if count( Remaining Waiting List ) > 0 then reassign next passenger( Remaining Waiting List, Updated Reassigned Passengers List, Flights ) else Updated Reassigned Passengers List
```

### DMN-09

- Source: Camunda DMN documentation: hit policies (decision table)
- URL: https://docs.camunda.io/docs/components/modeler/dmn/decision-table-hit-policy/
- Intent: Choose a dish from season and temperature; as written the two rows overlap at 21 degrees, which a Unique hit policy rejects.
- Tags: decision-table, comparison, enum-state, priority/salience

```
Season | Temperature | Dish
Summer | > 20        | Light salad
Summer | < 22        | Cold soup
```

### ACE-01

- Source: Attempto Controlled English (ACE in a Nutshell)
- URL: http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html
- Intent: Whenever a card is valid, some customer inserts that card.
- Tags: join-2-types, existence, enum-state

```
If a card is valid then a customer inserts it.
```

### ACE-02

- Source: Attempto Controlled English (ACE in a Nutshell)
- URL: http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html
- Intent: No customer inserts three or more cards.
- Tags: count, negation, join-2-types

```
No customer inserts more than 2 cards.
```

### ACE-03

- Source: Attempto Controlled English (ACE in a Nutshell)
- URL: http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html
- Intent: One and the same card is inserted by all customers.
- Tags: universal, existence, join-2-types

```
There is a card that every customer inserts.
```

### LE-01

- Source: Logical English (Kowalski et al.): citizenship example
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/0_citizenship.pl
- Intent: Someone becomes a British citizen on their birth date if born in the UK after commencement to a parent who was then a British citizen or settled in the UK.
- Tags: backward-chaining/definition, same-type-multi, join-2-types, correlation-by-key, date-to-date

```
a person acquires British citizenship on a date
if the person is born in the UK on the date
and the date is after commencement
and an other person is the mother of the person
    or the other person is the father of the person
and the other person is a British citizen on the date
    or the other person is settled in the UK on the date.
```

### LE-02

- Source: Logical English: family example
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/a_family_example.pl
- Intent: X is Z's grandfather when X is the father of someone who is a parent of Z.
- Tags: backward-chaining/definition, same-type-multi, join-3plus-types, correlation-by-key

```
a person X is a grandfather of a person Z
    if X is a father of a person Y
    and Y is a parent of Z.
```

### LE-03

- Source: Logical English: subsets example
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/012_subsets.le
- Intent: A is a subset of B when everything that belongs to A also belongs to B.
- Tags: backward-chaining/definition, universal, same-type-multi, collection-membership

```
a set A is a subset of a set B
	if set A is a set
    and set B is a set
    and  for all cases in which
	a thing belongs to set A
	it is the case that
	the thing belongs to set B.
```

### LE-04

- Source: Logical English: loan agreement (event calculus style)
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/7_loan_agreement.pl
- Intent: At the end of 2 June 2014 the lender becomes liable if the borrower requested 1000 on 1 June and the lender never advanced it.
- Tags: absence-in-window/timeout, sequence, negation, modify/insert/retract, date-to-date, join-2-types

```
it becomes the case that
    lender is liable to litigation
when
    it is the end of 2014-06-02
if borrower requested 1000 on 2014-06-01
and it is not the case that
    lender advanced 1000 on a date.
```

### LE-05

- Source: Logical English: loan agreement
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/7_loan_agreement.pl
- Intent: At the end of a due date, a payment becomes potentially defaulted if the amount due that day has not been paid on any date.
- Tags: absence-in-window/timeout, negation, date-to-date, modify/insert/retract, join-2-types, same-type-multi

```
it becomes the case that
    a payment is potentially defaulted
when
    it is the end of a date
if the payment is that borrower pays an amount to lender
and the amount is due on the date from borrower to lender
and it is not the case that
    borrower paid the amount to lender on a second date.
```

### LE-06

- Source: Logical English: ISDA agreement
- URL: https://github.com/LogicalContracts/LogicalEnglish/blob/main/kb/010_isda_agreement.pl
- Intent: A party may designate an early-termination date up to 20 days ahead if the other party's default is continuing, notice is given, and automatic early termination does not apply.
- Tags: same-type-multi, join-3plus-types, date-arithmetic, date-to-date, negation, exception/override, backward-chaining/definition, sequence

```
it is permitted that a party designates at a time T2 that Early Termination in respect of all outstanding Transactions occurs at a time T3
if  an Event of Default occurs with respect to an other party at a time T1
and the Event is continuing at T2
and the party gives notice to the other party at T2 that the Event occurs at T1
and T2 is on or before T3
and T3 is not more than 20 days after T2
and it is not the case that
	the Schedule specifies that Automatic Early Termination applies to the other party for the Event of Default.
```

### CAT-01

- Source: Catala: US tax code section 121
- URL: https://github.com/CatalaLang/catala-examples/blob/master/us_tax_code/section_121.catala_en
- Intent: The ownership requirement is met if, in the five years before the sale, the periods of ownership add up to at least 730 days.
- Tags: sum/min/max/avg, date-arithmetic, temporal-window, comparison, backward-chaining/definition

```
  rule requirements_ownership_met
  under condition aggregate_periods_from_last_five_years of property_ownage >= 730 day
  consequence fulfilled
```

### CAT-02

- Source: Catala: US tax code section 121
- URL: https://github.com/CatalaLang/catala-examples/blob/master/us_tax_code/section_121.catala_en
- Intent: Sum, over the given periods, the part of each period that falls within the five years before the sale date.
- Tags: sum/min/max/avg, filtered-aggregate, date-arithmetic, date-to-date, else-branch, backward-chaining/definition

```
  definition aggregate_periods_from_last_five_years of periods equals
    Duration.sum of
      (
        map each period among periods to
          if date_of_sale_or_exchange <= period.begin + 5 year then
            period.end - period.begin
          else
            (
              if date_of_sale_or_exchange >= period.end + 5 year then
                0 day
              else ((period.end + 5 year) - date_of_sale_or_exchange)
            )
      )
```

### CAT-03

- Source: Catala: US tax code section 121 (joint returns)
- URL: https://github.com/CatalaLang/catala-examples/blob/master/us_tax_code/section_121.catala_en
- Intent: For a joint return, the condition holds if either spouse meets the ownership test, both meet the use test, and neither is disqualified by a recent other sale.
- Tags: same-type-multi, enum-state, negation, backward-chaining/definition

```
  rule section_121_b_2_A_condition
  under condition
    (return_type with pattern JointReturn)
    and
    (
      section121Person1.requirements_ownership_met
      or section121Person2.requirements_ownership_met
    )
    and
    (
      section121Person1.requirements_usage_met
      and section121Person2.requirements_usage_met
    )
    and (not (section121Person1.section_121_b_3_applies))
    and (not (section121Person2.section_121_b_3_applies))
  consequence fulfilled
```

### CAT-04

- Source: Catala: US tax code section 121 (exception)
- URL: https://github.com/CatalaLang/catala-examples/blob/master/us_tax_code/section_121.catala_en
- Intent: The gain cap is $250,000, except that it is $500,000 when the joint-return condition holds.
- Tags: exception/override, default-value, backward-chaining/definition

```
scope Section121SinglePerson:
  definition gain_cap equals $250,000
...
  exception
  definition gain_cap
  under condition section_121_b_2_A_condition
  consequence equals
    $500,000
```

### CAT-05

- Source: Catala: US tax code section 121
- URL: https://github.com/CatalaLang/catala-examples/blob/master/us_tax_code/section_121.catala_en
- Intent: The exclusion is unavailable if another sale that used the exclusion took place within the two years before this sale.
- Tags: same-type-multi, date-arithmetic, date-to-date, temporal-window, null-check, backward-chaining/definition

```
  rule section_121_b_3_applies
  under condition
    other_section_121a_sale
    with pattern MostRecentSaleWhereSection121aApplied content other_sale
    and date_of_sale_or_exchange <= other_sale.date_of_sale_or_exchange + 2 year
  consequence fulfilled
```

### OPA-01

- Source: Oracle Policy Modeling: what is a rule
- URL: https://docs.oracle.com/html/E79061_01/Content/Writing%20rules/What_is_a_rule.htm
- Intent: A person counts as a full-time student if studying a full load and not holding a full-time job.
- Tags: backward-chaining/definition, negation, enum-state

```
the person is a full-time student if
the person is studying a full-time load and
the person does not have a full-time job
```

### OPA-02

- Source: Oracle Policy Modeling: entity functions
- URL: https://docs.oracle.com/html/E79061_01/Content/Rules%20using%20entity%20instances/Use_an_entity%20_or_relationship_in_a_rule.htm
- Intent: A family is ready to travel overseas if every one of its children has a passport.
- Tags: universal, join-2-types, backward-chaining/definition

```
the family is ready to travel overseas if
ForAll(the family's children, the child has a passport)
```

### OPA-03

- Source: Oracle Policy Modeling: entity functions
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: The playground has good equipment if at least one child is happy.
- Tags: existence, join-2-types, backward-chaining/definition

```
the playground has good equipment if
    at least one of the children is happy
```

### OPA-04

- Source: Oracle Policy Modeling: entity functions (alias)
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: A person has the higher taxable income of a couple if their income exceeds their spouse's.
- Tags: same-type-multi, self-join-inequality, comparison, backward-chaining/definition, correlation-by-key

```
the person has the highest taxable income if
    ForScope(the person's spouse, the spouse)
        the person's income > the spouse's income
```

### OPA-05

- Source: Oracle Policy Modeling: entity functions (alias)
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: A person has one large party if every dependent shares the person's birthday.
- Tags: universal, same-type-multi, date-to-date, backward-chaining/definition, correlation-by-key

```
the person has one large party if
    for all of the person's dependents (the dependent)
        the person's birthday = the dependent's birthday
```

### OPA-06

- Source: Oracle Policy Modeling: entity functions
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: A plan has incompatible products if any of its products is on a different network from the plan.
- Tags: existence, join-2-types, self-join-inequality, backward-chaining/definition

```
the plan has incompatible products if
    ExistsScope(the plan's products)
        the plan's network <> the product's network
```

### OPA-07

- Source: Oracle Policy Modeling: entity functions (alias)
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: As published: a child is a twin if another child has the same date of birth and (sic) a different mother; the example shows comparing two instances of the same entity.
- Tags: same-type-multi, existence, self-join-inequality, date-to-date, backward-chaining/definition

```
the child is a twin if
    ExistsScope(the children, the other child)
        the child's date of birth = the other child's date of birth and
        the child's mother <> the other child's mother
```

### OPA-08

- Source: Oracle Policy Modeling: entity functions
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: The claimant's total boarding-school cost is the sum of annual fees over those children who attend a boarding school.
- Tags: sum/min/max/avg, filtered-aggregate, join-2-types, backward-chaining/definition

```
the total cost of boarding school fees for the claimant = InstanceSumIf(the claimant's children, the annual school fees for the child, the child attends a boarding school)
```

### OPA-09

- Source: Oracle Policy Modeling: entity functions
- URL: https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm
- Intent: Count the claimant's children who are school students.
- Tags: count, filtered-aggregate, join-2-types, backward-chaining/definition

```
the number of school students that the claimant has = InstanceCountIf(the claimant's children, the child is a school student)
```

### COR-01

- Source: Progress Corticon 5.6.1 rule modelling guide (collections)
- URL: https://documentation.progress.com/output/Corticon/5.6.1/html/corticon/test-yourself-answers-3a-collections.html
- Intent: A movie's DVDs have at least 100 units available in total; some DVD extra of a movie has deleted scenes; an actor has more than three roles.
- Tags: sum/min/max/avg, count, existence, join-2-types, join-3plus-types, comparison

```
mdvd.quantityAvailable ->sum >= 100 where mdvd is an alias for Movie.dVD
mdextras ->exists(deletedScenes=T) where mdextras is an alias for Movie.dVD.extras
aroles ->size > 3 where aroles is an alias for Actor.roles
```

## 2. Construct inventory

### 2.1 Tag counts

| Tag | Examples | Ids (first few) |
|---|---|---|
| comparison | 44 | IBM-01, IBM-02, IBM-03, IBM-06, IBM-07, IBM-08, ... |
| enum-state | 31 | IBM-03, IBM-06, IBM-11, IBM-12, IBM-25, DRL-03, ... |
| negation | 17 | IBM-14, IBM-25, DRL-04, DRL-20, SBVR-02, SBVR-04, ... |
| existence | 20 | IBM-08, IBM-12, IBM-13, DRL-09, DRL-12, DRL-23, ... |
| absence | 15 | IBM-14, IBM-19, IBM-24, DRL-03, DRL-08, DRL-09, ... |
| universal | 11 | DRL-28, DRL-29, SBVR-01, SBVR-06, SBVR-08, SBVR-15, ... |
| count | 16 | IBM-11, IBM-17, IBM-20, IBM-22, IBM-23, DRL-24, ... |
| sum/min/max/avg | 15 | IBM-09, IBM-10, IBM-18, IBM-30, DRL-13, DRL-30, ... |
| filtered-aggregate | 14 | IBM-06, IBM-11, IBM-12, IBM-30, DRL-22, DRL-24, ... |
| collection-membership | 15 | IBM-06, IBM-07, IBM-08, IBM-12, IBM-13, DRL-11, ... |
| arithmetic | 14 | IBM-30, DRL-03, DRL-06, DRL-11, DRL-18, DRL-19, ... |
| date-arithmetic | 12 | IBM-04, IBM-21, IBM-23, IBM-25, IBM-27, IBM-30, ... |
| date-to-date | 22 | IBM-04, IBM-05, IBM-24, IBM-26, IBM-27, IBM-28, ... |
| string-op | 3 | IBM-23, DRL-34, FLK-01 |
| null-check | 7 | IBM-16, DRL-18, ESP-17, ESP-18, SID-03, SID-06, ... |
| else-branch | 4 | IBM-02, SID-03, DMN-07, CAT-02 |
| multiple-actions | 7 | IBM-01, IBM-18, IBM-19, DRL-03, DRL-13, DRL-23, ... |
| modify/insert/retract | 25 | IBM-01, IBM-18, IBM-25, DRL-03, DRL-05, DRL-06, ... |
| join-2-types | 68 | IBM-02, IBM-04, IBM-05, IBM-06, IBM-07, IBM-08, ... |
| join-3plus-types | 25 | IBM-03, IBM-23, IBM-29, IBM-30, DRL-04, DRL-06, ... |
| same-type-multi | 57 | IBM-04, IBM-06, IBM-17, IBM-19, IBM-22, IBM-28, ... |
| self-join-inequality | 19 | IBM-04, IBM-19, DRL-03, DRL-11, DRL-22, DRL-26, ... |
| correlation-by-key | 62 | IBM-03, IBM-04, IBM-05, IBM-17, IBM-18, IBM-20, ... |
| backward-chaining/definition | 28 | IBM-20, DRL-01, DRL-02, DRL-05, DRL-21, DRL-22, ... |
| recursion | 5 | DRL-01, DRL-02, DRL-18, DRL-19, DMN-07 |
| priority/salience | 5 | DRL-12, DRL-15, DRL-19, DRL-33, DMN-09 |
| exception/override | 6 | DRL-04, DRL-20, ESP-18, RS-02, LE-06, CAT-04 |
| temporal-window | 32 | IBM-05, IBM-17, IBM-18, IBM-19, IBM-20, IBM-22, ... |
| sequence | 32 | IBM-19, IBM-26, IBM-27, DRL-35, DRL-36, DRL-39, ... |
| repetition | 8 | ESP-04, ESP-06, ESP-09, ESP-13, ESP-14, SID-02, ... |
| absence-in-window/timeout | 20 | IBM-22, IBM-23, IBM-24, IBM-25, DRL-16, DRL-17, ... |
| every/re-arming | 23 | IBM-07, IBM-17, IBM-21, DRL-36, ESP-01, ESP-02, ... |
| truth-maintenance | 5 | DRL-04, DRL-05, DRL-12, DRL-13, DRL-20 |
| decision-table | 2 | DMN-06, DMN-09 |
| default-value | 6 | IBM-02, IBM-16, DRL-14, RS-08, DMN-06, CAT-04 |

Grouped totals (an example can fall in several groups):

| Group | Examples |
|---|---|
| any join (join-2-types, join-3plus-types, same-type-multi or correlation-by-key) | 129 |
| join across different types (join-2-types or join-3plus-types) | 92 |
| same-type-multi | 57 |
| temporal or sequence (temporal-window, sequence, repetition, absence-in-window/timeout, every/re-arming) | 56 |
| backward-chaining/definition or recursion | 30 |
| aggregates (count, sum/min/max/avg, filtered-aggregate) | 35 |
| single-entity rules with no join, aggregate or temporal tag | 13 |

### 2.2 Multiple entities of the same type: how each system introduces, names and correlates them

This is the construct the corpus was built to probe. Every system surveyed needs an explicit naming device as soon as a rule mentions two things of one type; none of them manages it with plain articles alone.

| System | How a second (third, ...) entity of the same type is introduced and named | How the two are told apart / kept distinct | Verbatim example (corpus id) |
|---|---|---|---|
| IBM BAL (ODM, ADS, Decision Server Insights) | One `set '<name>' to a <type> ...;` line per entity in the `definitions` part. The implicit variable (`the customer`) stops being available once a second one is needed. Inside the `where` of the line that defines a variable, the entity being defined is `this <type>` (or `each <type>` for a collection). | Nothing automatic. The author writes an ordering or inequality in the `where`; otherwise the rule fires for every permutation. | `set 'flight1' to a flight in the flights of 'the customer';` / `set 'flight2' to a flight in the flights of 'the customer' where the scheduled departure time of this flight is after the scheduled arrival time of 'flight1';` (IBM-04). Also `set 'Trip1' ...; set 'Trip2' ...;` (IBM-28). |
| IBM BAL, event rules | The triggering event is named in the `when` line; earlier events of the same type are bound in `definitions` with a time restriction. | Time ordering (`is after`, `during the last period of ... before LAST`). | `when a zone enter occurs , called LAST` / `set 'previous zone enter' to a zone enter during the last period of 20 minutes before LAST ;` (IBM-19). |
| Drools DRL | One pattern per entity, each with its own binding: `$c1: Cell(...)`, `$c2: Cell(...)`. | Explicit `this != $c1`, or an ordering on a field, or `not` with an inequality. The CEP docs warn that the bound event "must be explicitly excluded". | `$c2: Cell( this != $c1, free == $f1 ) from $cg.cells` (DRL-27); `not(Heartbeat(this != $h, this after[0s,10s] $h) ...)` (DRL-36); `f2 : Fibonacci( sequence == (s1 + 1 ), value != -1 )` (DRL-18). |
| Drools queries (backward chaining) | Logic variables; the same variable name in two positional arguments is the join. | Different variable names; no implicit distinctness. | `( Location( z, y; ) and isContainedIn( x, z; ) )` (DRL-01); `d := Door(id, name, x, y;) or d := Door(id, name, y, x;)` (DRL-21). |
| Drools DSL (sentence templates) | Not supported by the sentence layer itself: each sentence expands to a fixed pattern with fixed binding names. Two sentences about a person produce two unrelated `Person` patterns. | Only by writing a dedicated sentence that hard-codes both bindings. | `There is a person with name of "Bob" And Person is at least 30 years old and lives in "Utah"` expands to `Person(name="Bob") and Person(age >= 30, location="Utah")` (DRL-34). |
| Esper EPL patterns | Event tags: `tag=EventType(filter)`. Repeats get indexed tags (`a[0]`, `a[1]`). | Filter inequalities written against earlier tags. | `trade2=Trade(... userId != trade1.userId and ccypair = trade1.ccypair ...)`, `userId not in (trade1.userId, trade2.userId)` (ESP-12); `every e1=RfidEvent -> e2=RfidEvent(assetId=e1.assetId)` (ESP-02). |
| Esper joins / match_recognize | Stream aliases (`as fraud`, `as withdraw`); pattern variables (`A`, `B`) each defined by a condition. | Position in the row pattern; `partition by` scopes the comparison to one key. | `pattern (A B{2} ) define B as B.mytimestamp = A.mytimestamp` (ESP-13); `partition by device` (ESP-21). |
| Siddhi | Event references `e1=`, `e2=`; collections `e2[0]`, `e2[last]`. | Sequence position plus filter conditions. | `from every( e1=TempStream ) -> e2=TempStream[ e1.roomNo == roomNo and (e1.temp + 5) <= temp ]` (SID-01). |
| SBVR Structured English | Subscripts on the term (`rental1`, `rental2`) and the keyword `another`. The spec defines `another` as "existential quantification plus a condition that the referent thing is not the same thing as the referent of the previous use of the term". Later mentions use the definite article or the subscripted term. | Built into `another` (distinctness is part of its meaning). | `If the renter who is responsible for some rental1 is responsible for another rental2 then it is obligatory that the rental period of rental1 does not overlap the rental period of rental2.` (SBVR-10). |
| SBVR / RuleSpeak, one entity in two roles | Role nouns rather than variables: the same type appears under two role names. | Role names. | `the drop-off branch of the rental is not the return branch of the rental` (SBVR-02). |
| DMN / FEEL | Named parameters of a function or decision (`Passenger1`, `Passenger2`); iteration variables (`some x in ..., y in ...`); inside a filter the current element is implicit (`item`, or bare property names) while the other entity is a named variable. | Parameter names; nothing enforces distinctness. | `Flights[ From = Original Flight.From and ... and Departure > Original Flight.Departure ... ][1]` (DMN-05); decision-table inputs `Passenger1.Status`, `Passenger2.Status`, `Passenger1.Miles` with cell `>= Passenger2.Miles` (DMN-06). |
| Logical English | Either a variable letter after the noun (`a person X`, `a person Y`, `a time T1`) or an ordinal/`other` modifier (`an other person`, `a second date`). Subsequent mentions use `the other person`, `X`, `T2`. | Variable identity only; distinctness is not implied. | `a person X is a grandfather of a person Z if X is a father of a person Y and Y is a parent of Z.` (LE-02); `an other person is the mother of the person` (LE-01). |
| Oracle Policy Automation | An alias introduced by the quantifier: `ExistsScope(<relationship>, <alias>)`, `for all of <relationship> (<alias>)`. Oracle's reference labels this "Remove ambiguity when reasoning about more than one instance of the same entity". | The alias phrase (`the other child`); the outer instance keeps the plain name. | `ExistsScope(the children, the other child)` / `the child's date of birth = the other child's date of birth` (OPA-07); `ForScope(the person's spouse, the spouse)` (OPA-04). |
| Catala | Two named sub-scope instances of the same scope. | Instance names. | `section121Person1.requirements_ownership_met or section121Person2.requirements_ownership_met` (CAT-03). |
| ACE | A variable as an apposition (`John inserts a card A.`) or anaphora (`it`, `the card`). | Variable letters. | `If a card is valid then a customer inserts it.` (ACE-01). |
| Corticon | Aliases declared in the rulesheet scope; "it's necessary to use a unique alias to refer to each collection". | Alias names. | `mdvd.quantityAvailable ->sum >= 100 where mdvd is an alias for Movie.dVD` (COR-01). |

Observations that matter for a new language:

1. **Three naming styles exist**: free names chosen by the author (BAL quoted names, DRL `$x`, Esper tags, OPA aliases, DMN parameters), numbered/lettered terms (SBVR `rental1`, LE `a person X`, Catala `Person1`), and ordinal or contrastive modifiers (SBVR `another`, LE `an other person` / `a second date`, OPA `the other child`). The contrastive modifier is the only style that reads as English without a declaration block, and only SBVR gives it a distinctness meaning.
2. **Distinctness is almost never implied.** Only SBVR's `another` carries "not the same thing". In BAL, DRL, Esper, FEEL and Logical English, two variables of one type can bind the same object unless the author adds an inequality. IBM documents the consequence: "the rule might be applied to different permutations of the same objects ... If the rule referred to three customers, the rule would fire six times."
3. **Symmetry breaking is done by hand**, usually with an ordering rather than an inequality: `rowNo > $rano` (Sudoku X-wing), `is after the scheduled arrival time of 'flight1'` (IBM-04), `date < $date` under `not` (DRL-03), sequence order in CEP.
4. **Self-reference inside the defining clause needs its own word**: BAL `this flight` / `each customer`, FEEL `item`, DRL `this`. Without it, a `where` on the second entity cannot mention itself and the first one in the same clause.
5. **Sets of same-type entities are named too**, then picked from: `set 'gold customers' to all customers in ... where ...; set 'senior gold customer' to a customer in 'gold customers' where ...` (IBM-06).

### 2.3 "The same X" joins

| System | Device | Verbatim example |
|---|---|---|
| IBM BAL | Navigation from a shared parent (`in the flights of 'the customer'`), so the key is never stated; in event rules the "bound entity" correlates all events implicitly; calendar sameness has dedicated operators. | `set 'flight2' to a flight in the flights of 'the customer'` (IBM-04); `'the return' is in the same calendar week as 'the purchase'` (IBM-05); `this airport closed event is on the same calendar day as the scheduled departure time of 'the flight'` (IBM-29). |
| Drools DRL | Field-to-binding equality in the later pattern, or positional unification in queries. | `Ticket( customer == customer, status == "New" )` (DRL-16); `not Fire( room == s.room )` (DRL-08); `accountNo == $acc.accountNo` (DRL-06); `Location( character, room; )` then `Location(thing, room; thing != character)` (DRL-22). |
| Drools DSL | The join is frozen inside the sentence template. | `There is a "{subscription}" customer with a ticket status of "{status}"` (DRL-17). |
| Esper | Filter equality against an earlier tag; `where` equality between stream aliases; `partition by` / `group by` / a keyed context when the whole statement is per key. | `B(id=a.id) -> C(id=a.id)` (ESP-03); `where fraud.accountNumber = withdraw.accountNumber` (ESP-11); `partition by device` (ESP-21); `group by ip_src` (ESP-10). |
| Siddhi | Filter equality against an earlier event reference. | `e2=TempStream[e1.roomNo==roomNo]` (SID-02). |
| Flink CEP | Keyed stream outside the pattern; in prose, "for any account". | "any account that makes a small transaction immediately followed by a large one" (FLK-03). |
| SBVR SE | Definite back-reference (`the rental`) and relative clauses; no key is named. | `a credit card that is in the name of the renter who is responsible for the rental` (SBVR-05); `the car group that is claimed by the car movement` (SBVR-07). |
| RuleSpeak | Chains of qualifying phrases added until every noun is anchored. | `the outstanding balance of the account held by the customer that places the order` (RS-05). |
| DMN / FEEL | Equality inside a list filter between the implicit element and an outer variable. | `rebooked list[ Flight Number = flight.Flight Number ]` (DMN-04); `list contains( Cancelled Flights, Flight Number )` (DMN-03). |
| Logical English | Repeating the same noun with the definite article (or the same variable letter). | `the person is born in the UK on the date and ... the other person is a British citizen on the date` (LE-01). |
| OPA | Possessive attribute equality between the entity and its alias. | `the person's birthday = the dependent's birthday` (OPA-05). |
| "Same value, whatever it is" | Only CEP languages and logic variables say this directly. | `B as B.mytimestamp = A.mytimestamp` (ESP-13); FEEL/BAL need an explicit second variable. |

Two patterns account for nearly all joins in the corpus: **navigation** (the second entity is reached through a relationship of the first, so no key is mentioned: BAL, SBVR, RuleSpeak, OPA, FEEL paths) and **key equality** (two independently matched facts are tied by an attribute: DRL, Esper, Siddhi, LE). Business-facing languages overwhelmingly use navigation; engine-facing languages use key equality. A language that compiles to a pattern-matching engine has to translate the first into the second, and has to offer the second directly for facts that have no navigable relationship (events, independent records).

### 2.4 Other constructs: how each system says them

**Absence ("there is no")**
- BAL: `there is no customer in the customers of bank where the age of this customer is at least 60` (IBM-14)
- DRL: `not Fire( room == s.room )` (DRL-08); nested `not ( $p : Product( name == "Fish Food") && Purchase( product == $p ) )` (DRL-23)
- SBVR: `No open rental may authorize a driver who is barred.` (SBVR-06)
- ACE: `There is no customer who inserts a card.` (page example); `No customer inserts more than 2 cards.` (ACE-02)
- Logical English: `it is not the case that lender advanced 1000 on a date.` (LE-04)
- Esper: `and not A` inside a pattern (ESP-05, ESP-08); outer join `where login.accountNumber is null` (ESP-17)
- FEEL: no direct form in the pages read; expressed as `count(list[filter]) = 0` or `not(some ...)` (not quoted from a source)

**Existence**
- BAL: `there is at least one item in the items of 'some purchase' where the price of this item is more than 10000` (IBM-08)
- DRL: `exists( Politician( honest == true ) )` (DRL-12)
- FEEL: `some x in [1,2,3] satisfies x > 2`
- OPA: `at least one of the children is happy` / `Exists(the children, the child is happy)` (OPA-03)
- SBVR: `each operating company has at least one insurer` (SBVR-15)
- Corticon: `mdextras ->exists(deletedScenes=T)` (COR-01)

**Universal ("every / for all")**
- BAL: no direct construct in the pages read; an IBM Ideas entry asks for `every (object)` because authors "now mostly use the complex to read 'there is no (object) to which the conditions do not apply'".
- DRL: `forall( $emp : /employees[ type == "fulltime" ] /employees[ this == $emp, badgeColor = "red" ] )` (DRL-28); the docs state `forall( p1 p2 p3 ...)` is equivalent to `not( p1 and not( and p2 p3 ... ) )`.
- FEEL: `every x in [1,2,3] satisfies x >= 1`
- SBVR: `each driver who is authorized for a rental is qualified` (SBVR-01)
- OPA: `each of the children is at home` / `ForAll(the children, the child is at home)` / `for all of the person's cats the cat is happy`
- Logical English: `for all cases in which a thing belongs to set A it is the case that the thing belongs to set B` (LE-03)
- ACE: `Every customer inserts a card.`

**Count and "at least N"**
- BAL: `there are at least 10 customers in the customers of bank where the category of each customer is Gold` (IBM-11); `the number of purchase events during the last period of 7 days is at least 3` (IBM-17)
- DRL: `$alarms : List( size >= 3 ) from collect( Alarm( system == $system, status == 'pending' ) )` (DRL-32)
- FEEL: `count( rebooked list[ Flight Number = flight.Flight Number ] )` (DMN-04)
- Esper: `having count(*) >= 5` (ESP-09); filtered `count(*, port IN (9000, 9001, 9002)) >= 4` (ESP-10)
- SBVR: `each rental has at most three additional drivers` (SBVR-12); `exactly one requested car group`
- OPA: `InstanceCountIf(the claimant's children, the child is a school student)` (OPA-09)
- Corticon: `aroles ->size > 3` (COR-01)

**Sum / min / max / average, with a filter**
- BAL: `the total amount of all coupons in the coupons of customer is at least 150` (IBM-09); `the average price of all tickets in the tickets of trip is between 100 and 200` (IBM-10); filter via a named collection (IBM-30)
- DRL: `accumulate( /readings( sensor == $s, $temp : temperature ); $min : min( $temp ), $max : max( $temp ), $avg : average( $temp ); $min < 20, $avg > 70 )` (DRL-30)
- Esper: `select a.custId, sum(a.price + b.price) ...` (ESP-01)
- OPA: `InstanceSumIf(the claimant's children, the annual school fees for the child, the child attends a boarding school)` (OPA-08)
- Catala: `Duration.sum of ( map each period among periods to ... )` (CAT-02)
- Corticon: `mdvd.quantityAvailable ->sum >= 100` (COR-01)

**Collection membership**
- BAL: `a customer in 'gold customers'` (IBM-06); `the countries of the addresses of customers contain "France"` (IBM-13)
- DRL: `this in ( $joe, $bob, $tom )` (DRL-11); `free contains $i` (DRL-26); `person memberOf $europeanDescendants` (language reference)
- Esper: `userId in ('U1000','U1001','U1002')`, `userId not in (trade1.userId, trade2.userId)` (ESP-12)
- FEEL: `list contains( Cancelled Flights, Flight Number )` (DMN-03); decision-table cell `"silver","bronze"` (DMN-06)

**Else / default**
- BAL: `else set discount to 5;` (IBM-02). IBM notes the `else` runs only when the `definitions` matched.
- FEEL: `if count( Remaining Waiting List ) > 0 then ... else ...` (DMN-07); decision-table default output (DMN-06)
- Catala: base `definition gain_cap equals $250,000` plus `exception` (CAT-04)
- DRL: no else in the examples read; two rules with complementary conditions (DRL-13 / DRL-14) or tiered ranges (DRL-25)

**Exception / override ("unless")**
- DRL: `@Defeasible @Defeats( "AllBirdsFly" )` (DRL-20); negative logical insertion `insertLogical( new ChildBusPass( p ), "neg" )` (DRL-04)
- Catala: `exception definition gain_cap under condition ... consequence equals $500,000` (CAT-04)
- RuleSpeak / SBVR: restricted permission `may ... only if`, `It is permitted that ... only if` (RS-03, SBVR-05)
- DMN: hit policy and row order (DMN-09)
- Logical English: `and it is not the case that the Schedule specifies that Automatic Early Termination applies ...` (LE-06)

**Definitions / backward chaining / recursion**
- DRL: `query isContainedIn( String x, String y ) Location( x, y; ) or ( Location( z, y; ) and isContainedIn( x, z; ) ) end` (DRL-01)
- Logical English: `a person X is a grandfather of a person Z if ...` (LE-02)
- OPA: `the person is a full-time student if ...` (OPA-01) (conclusion first, conditions after)
- Catala: `rule requirements_met under condition requirements_ownership_met and requirements_usage_met consequence fulfilled`
- FEEL: named boxed expressions and a self-calling function (DMN-07)
- BAL (Insights): aggregate definitions in the business model, `the purchase count of a customer is aggregated from purchase events, where ... as the number of purchase events available for 30 days.` (IBM-20)
- Catala explicitly notes "we don't allow for recursion" in the section 121 source comments.

**Truth maintenance (holds only while the premises hold)**
- DRL: `insertLogical( new Hope() )` (DRL-12), `insertLogical(new IsChild($p))` (DRL-05)
- BAL (Insights): `make it true that 'the order' is late;` (IBM-25) (an assertion, not retracted automatically as far as the page shows)
- SBVR, OPA, Catala, LE: implicit, because rules are definitional (the conclusion is recomputed).

**Sequence ("followed by")**
- Esper: `every a=A -> (B(id=a.id) -> C(id=a.id)) where timer:within(1 hour)` (ESP-03); strict adjacency via `match_recognize ... pattern (A B)` (ESP-21)
- Siddhi: `->` for "eventually followed by", `,` for "immediately followed by" (SID-01 vs SID-06)
- Flink: `.next(...)`, `.followedBy(...)`, `.followedByAny(...)` (three contiguity modes)
- DRL: `AckOrder(id == $id, this after[0,10s] $bo)` (DRL-39)
- BAL: `'the flight rescheduled' is after 'the bag loaded'` (IBM-26); `this purchase event is after 2 hours after 'the departure time'` (IBM-27)
- Logical English: `it becomes the case that ... when ... if ...` (LE-04)

**Temporal window**
- BAL: `during the last period of 7 days` (IBM-17); `over the last period of 1 week` (IBM-20); `during the period of 1 day after 'recent purchase'` (IBM-22)
- DRL: `over window:time(10m)`, `over window:length(100)` (DRL-38); `this after[0s,10s] $f` (DRL-35)
- Esper: `where timer:within(10 min)` (ESP-12); `#time(30 sec)` (ESP-11)
- Siddhi: `within 10 min` (SID-01)
- Flink: `.within(Time.seconds(10))` (FLK-02)
- Catala: date arithmetic only, `date_of_sale_or_exchange <= other_sale.date_of_sale_or_exchange + 2 year` (CAT-05)

**Absence in a window / timeout**
- BAL: `when a purchase event has occurred 1 day ago ... if the number of purchase events during the period of 1 day after 'recent purchase' is 0` (IBM-22); `when a pizza order has occurred, after a delay of the normal delivery time of this pizza order,` (IBM-25)
- DRL: `not(SprinklerActivated(this after[0s,10s] $f))` (DRL-35); rule attribute `duration 3000` (DRL-16)
- Esper: `every A -> (timer:interval(5 min) and not B)` (ESP-07)
- Siddhi: `-> not TempStream[...] for 5 min` (SID-05)
- Flink: `.notFollowedBy("end") ... .within(Time.seconds(10))` (FLK-02)
- Logical English: `when it is the end of 2014-06-02 if ... and it is not the case that lender advanced 1000 on a date.` (LE-04)

**Repetition**
- Esper: `[2] (a=A and not C)`, `pattern (g{2,} y{2})` (ESP-14), or unrolled by hand (ESP-04)
- Siddhi: `<1:>`, `+` (SID-02, SID-06)
- Flink: `.times(4)`, `.oneOrMore()`, `.timesOrMore(2)` (FLK-01)
- BAL / DRL: counted over a window instead (IBM-17, ESP-09 style), not as a sequence.

**Every / re-arming**
- Esper: `every` placement changes meaning: the reference contrasts `every ( A -> B )`, `every A -> B`, `A -> every B`, `every A -> every B`.
- Siddhi: `from every( e1=TempStream ) -> ...` vs. `from e1=... ->` (SID-01 vs SID-05)
- BAL: `when <event> occurs` fires per event; scheduled re-evaluation `the time of day of now is 12:00:00 AM` (IBM-21)
- DRL: implicit (every matching combination fires); `no-loop true` to stop self-retriggering (DRL-13)

**Priority**
- DRL: `salience 10` (DRL-15), agenda groups (DRL-23)
- DMN: hit policies (First, Rule order, Unique) (DMN-09)
- Catala: `exception` / `label` (CAT-04)
- BAL, SBVR, LE, OPA: none seen in the pages read.

**Decision tables**
- DMN: inputs may be attributes of two different parameters; cells may reference another input (`>= Passenger2.Miles`) (DMN-06)
- IBM ODM and Drools both have decision tables; no cell-level example was retrieved for either.

## 3. Hard cases

Examples judged hardest to state in a constrained English, with the reason. Ids refer to the corpus.

| # | Corpus id | Why it is hard |
|---|---|---|
| 1 | ESP-12 (three trades, three different users, same pair and direction, 10 min) | Three same-type entities; pairwise distinctness on one attribute, equality on two others, an order, and a window measured from the first. English needs "three trades by three different users with the same currency pair and direction"; a plural with a distributive "same/different" reading that no system surveyed supports directly. |
| 2 | DRL-11 (golf puzzle) | Four named same-type entities with all-pairs inequality on two attributes plus positional arithmetic (`position == $fred.position + 1`) and membership in the set of the others. "All different" is a global constraint; pairwise spelling is quadratic. |
| 3 | DRL-26 / DRL-27 (Sudoku hidden single, naked pair) | "Exactly one cell in the group", "no other cell of that group", "every third cell other than these two": needs *other*, *the only*, and set membership through a container, with the result applied to each remaining member. |
| 4 | DRL-03 (earliest cashflow first) | "The earliest X for the same account" is a superlative, expressed as "there is no other X of the account with an earlier date". Superlatives hide a same-type self-join with negation. |
| 5 | IBM-19 (immediately preceding zone entry) | "The previous event" equals: an earlier event in a window such that no event lies between. Same structure as #4 but over time; the BAL needs a definition, a `there is no ... where ... is after`, and an alias for the trigger. |
| 6 | ESP-16 (no Up within a minute, or Up arrives late) | Disjunction of an absence-with-timeout and a late arrival, both correlated to the Down event by equipment id; nested timers. The scope of "within" and "not" is the problem. |
| 7 | ESP-04 (three readings above 50 uninterrupted, same sensor, 90 s) | "Uninterrupted" means no contrary event between consecutive matches; "within 90 seconds of the first" anchors the window to one named element of the sequence. |
| 8 | ESP-22 (port scan life-cycle) | Stateful situation: detect, then report periodically, stop on one of two conditions, re-arm only after the count has dropped. This is a state machine, not a single rule; counts are of *distinct* values per composite key. |
| 9 | ESP-18 (suppress child event if parent went down before or after) | Suppression by a related event in a two-sided window (before *or after*), which forces a delay; parent-child correlation between events of the same type. |
| 10 | ESP-15 (keep alerting while silence persists) | Re-arming absence: "every 10 seconds for as long as no message arrives from that host". Two different "every" scopes in one sentence. |
| 11 | ESP-19 / IBM-25 (condition holds for a duration) | "Stays above 160 for five minutes" is absence of the contrary event in a window started by the first event, with the question of whether later qualifying events restart it. |
| 12 | DRL-36 (heartbeat) | The awaited event has the same type as the trigger and must be explicitly excluded from matching itself; English "no other heartbeat within 10 seconds" needs *other* to mean exactly that. |
| 13 | ESP-10 (N events of which M meet a sub-condition) | Two counts over the same window and key, one filtered: "ten ... of which at least four ...". Partitive constructions are rare in controlled languages (BAL needs two named collections). |
| 14 | IBM-30 (average daily spend during a trip) | Filtered sum divided by a duration converted to a unit, with a filter defined by two date comparisons against another entity; operator precedence in English arithmetic. |
| 15 | SBVR-05 / SBVR-08 (credit card in the name of the renter responsible for the rental; country of the site of the receiving branch of the movement) | Four-level navigation chains closed by a back-reference. Readable only because every link is a named relationship; attachment of each "that is" / "of" phrase is ambiguous without the vocabulary. |
| 16 | SBVR-10 (two rentals of one renter must not overlap) | Same-type pair, distinctness, shared owner, and interval overlap. Interval relations ("overlaps") must be vocabulary; spelling them with date comparisons is error-prone. |
| 17 | SBVR-06 (open only if each driver is not barred) | The annex lists five "synonymous" restatements mixing prohibition, restricted permission, *each* and *a*; the existential under negation ("if a driver ... is barred") versus the universal ("each driver ... is not barred") must be recognised as equivalent. |
| 18 | DRL-20 / CAT-04 / DRL-04 (penguins; gain cap exception; bad-behaviour bus pass) | Default-and-exception chains, including exceptions to exceptions. "Unless" has to bind to a specific earlier rule, which needs rule identity (names/labels) in the language. |
| 19 | DRL-34 (DSL: Bob and a person over 30 in Utah) | The English sentence reads as one person; the expansion is two unrelated patterns. Shows reference ambiguity when a noun is repeated without a determiner policy. |
| 20 | DRL-01 / LE-02 / DMN-07 (containment, grandfather, reassign next passenger) | Recursive definitions need named intermediate variables (the `z` in between) and a base case; English definitions tend to state only the recursive reading. |
| 21 | LE-06 (ISDA early termination) | Three time points (T1, T2, T3), two parties (the party / the other party), a bounded delay between two of the times, and a negated override; every noun phrase appears at least twice and must corefer correctly. |
| 22 | LE-01 (citizenship) | Mixed `and`/`or` where indentation carries precedence; "an other person" must stay the same individual across four lines. |
| 23 | SID-06 / SID-02 (peak detection; first and last reading between two regulator events) | Conditions that compare each event with the *previous* one in an open-ended run, and references to "the first" and "the last" of a collected run. |
| 24 | FLK-01 (running total constraint on a run) | The acceptance condition of the n-th event depends on an aggregate over the events accepted so far. |
| 25 | IBM-23 (trial period elapsed, no purchase) | The timeout length is an attribute of a related entity, not a constant. |

## 4. What goes wrong with natural-language rule authoring (practitioner and paper evidence)

Each item gives the source it was read from.

1. **Same-type variables multiply firings silently.** IBM: "When a rule refers to multiple objects of same type, the rule might be applied to different permutations of the same objects. In the example, there are two flights, so the rule fires two times. If the rule referred to three customers, the rule would fire six times." (IBM Decision Server Insights, "Types of rule variables", `con_write_rule_var_types.html`.)
2. **A definition is a hidden condition and a hidden loop.** IBM: "A rule with a definitions part and an if part expresses two types of conditions. The if part defines an explicit condition, and the definitions part defines an implicit condition that the rule variable must match existing data." If nothing matches, neither `then` nor `else` runs. Also: "It is not obvious that the rule contains a programming loop-like statement"; an over-inclusive binding can match "hundreds or even thousands of objects". (`con_write_def_rule_variables.html`, `con_multiple_events.html`.)
3. **Variable versus quantifier changes how often a rule fires.** IBM shows the same intent written with `set 'some item' to an item in ...` (fires once per item) and with `there is at least one item ...` (fires once) and recommends the latter. (`con_write_def_rule_variables.html`.)
4. **The implicit "the X" breaks as soon as there are two.** IBM: "If your rule requires you to refer to more than one occurrence of customer, you have to define the other variables explicitly ... In this case, the automatic variable will no longer be available in this rule." Declaring `set 'customer' to a customer;` is an error ("An automatic variable 'customer' is already declared"), and a ruleset parameter of the same name silently captures the reference. (ODM 8.9 "Setting up automatic variables".)
5. **Implicit "now".** IBM warning: "Expressions such as the last period of refer implicitly to the time now. The variable now might not refer to the time stamp of the event in the when <event> occurs clause." (`con_multiple_events.html`.)
6. **No positive universal; double negation.** IBM Ideas ADS-I-62 ("Extend BAL"): "We quite often need the construct 'every (object)' ... We now mostly use the complex to read 'there is no (object) to which the conditions do not apply'." Status "Future consideration", created 2020.
7. **Sentence-template DSLs are fragile and cannot compose.** Drools documentation: "the compiler transforms DSL rule files line by line"; without delimiters "all the text after 'Something is ' to the end of the line is captured"; "punctuation is easy to forget for rule authors using your DSL"; "It is currently not possible to use a line with a leading hyphen to insert text into other conditional element forms (e.g., 'accumulate')". The trouble-ticket DSL has to bake a two-entity join into one sentence (DRL-17), and chaining two sentences about a person yields two unrelated patterns (DRL-34). (Drools language reference, DSL section.)
8. **Inline aggregation code is unmaintainable.** Drools documentation: "The use of accumulate with inline custom code is not a good practice for several reasons, including difficulties on maintaining and testing rules that use them". (Drools language reference.)
9. **Self-matching in same-type absence.** Drools documentation: "The bound event $h must be explicitly excluded in order for the rule to be executed because the temporal constraint [0s, ...] does not inherently exclude that event from being matched again." (Drools rule engine documentation, CEP section.)
10. **Operator precedence in event patterns is not what readers assume.** Esper reference: `every A -> B or C` is read as `(every A) -> (B or C)`; "`A -> B or B -> A`" is parsed as `A -> (B or B) -> A`, "specify as (A -> B) or (B -> A) instead"; `every A where timer:within(10)` versus `every (A where timer:within(10))`. The reference spends a section distinguishing `every ( A -> B )`, `every A -> B`, `A -> every B` and `every A -> every B`, and warns that sub-expressions that never end consume resources, so the author "should carefully consider when subexpressions must end". (Esper event patterns chapter.)
11. **"Followed by" has several meanings.** Flink CEP documents three contiguity modes; for input a, c, b1, b2 the pattern "a b" gives no match (strict), {a b1} (relaxed) or {a b1}, {a b2} (non-deterministic relaxed). Siddhi separates `->` (eventually) from `,` (immediately). (Flink CEP docs; Siddhi query guide.)
12. **And/or scope.** ACE: "Coordination by and and or is governed by the standard binding order of logic, i.e. and binds stronger than or. Commas can be used to override the standard binding order." Kuhn's survey says of SBVR Structured English: "The syntax structure can be ambiguous (e.g., when using and and or in the same sentence), and so can be quantifier scopes". Logical English relies on indentation (LE-01). BAL offers list forms (`all / any / none of the following conditions are true:` with dashes) to avoid mixing. (ACE in a Nutshell; Kuhn, "A Survey and Classification of Controlled Natural Languages", Computational Linguistics 40(1), 2014; IBM ADS reference.)
13. **Article ambiguity.** SBVR defines "a, an" as "universal or existential quantification, depending on context based on English rules" and adds `a given` "to avoid ambiguity where the 'a' by itself could otherwise be interpreted as an existential quantification". ACE fixes scope by surface order: "Every customer inserts a card" versus "A card is inserted by every customer." (SBVR 1.2 Annex on Structured English; ACE in a Nutshell.)
14. **Equivalent paraphrases are not obviously equivalent, and some are ambiguous.** The EU-Rent annex gives several "synonymous statements" per rule and, for one of them, notes: "The second synonymous statement could be understood as either of: a. the price must be converted if a conversion is requested; b. a conversion must be requested so that the price can be converted". (SBVR 1.2 Annex G.)
15. **Missing anchors ("of what?").** Ross: "An order must not be shipped if the outstanding balance exceeds credit authorization" looks clear but "Outstanding balance of what? ... Credit authorization of what?"; the fix is to add the full chain of qualifications from a concept model. A second example ("Income must be greater than 20% of the estimated value if subject to litigation") raises "What is subject to litigation?". (brcommunity.com article c134.)
16. **Permission wording is misread.** Ross: "The Sentence Form '... may ... if ...' (without an 'only') should always be avoided. Statements using that Sentence Form are quite tricky and can be easily misunderstood"; "may" also has a "double usage in English" (permitted / might). Ross also argues that if-then phrasing invites trouble and that a rule should name a subject and reach "must" or "only" quickly. (brcommunity.com b472, b588.)
17. **To-many references need an explicit quantifier.** Oracle: "Anytime you refer from one entity to another entity in a 'to-many' relationship, you need to indicate whether one or all members of the target entity group need to satisfy the rule." Empty-set behaviour is called out: with zero instances Exists is false and For All is true. Aliases exist to "remove ambiguity when reasoning about more than one instance of the same entity". (Oracle Policy Modeling documentation.)
18. **Collections need unique aliases.** Corticon: "To ensure that the system knows precisely which collection (or copy) you are referring to in your rules, it's necessary to use a unique alias to refer to each collection." (Corticon 5.6.1 rule modelling guide.)
19. **Null quietly takes the else branch.** Camunda FEEL guide: "If the condition c doesn't evaluate to a boolean value (e.g. null), it executes the expression b." IBM ADS: a rule over an undefined variable "will not be applied" unless `is undefined` is tested. (Camunda FEEL control flow page; IBM ADS reference.)
20. **Overlapping table rows.** Camunda: with Unique hit policy an input matching two rows "violates the Unique hit policy and causes evaluation to fail"; authors must choose a hit policy to give overlap a meaning. (Camunda DMN hit policy page.)
21. **Controlled languages are easy to read and hard to write.** Kuhn: "Predictive editors are a popular approach to solve the problem that CNLs are easy to read but hard to write." (arXiv 1211.3643 abstract.)
22. **Manually authored event rules are slow and error-prone; LLM-generated rules are incomplete.** LLM4CEP poster (DEBS 2024): patterns "are typically defined by domain experts or learned from historical data, making rule generation reactive, time-consuming, and susceptible to human error". "Large language models for generating rules, yay or nay?" (arXiv 2406.06835): "LLMs generated less number of rules compared to experts" and "do not have the capacity to generate thresholds for each rule". RuleArena (arXiv 2412.08972): LLMs "struggle to identify and apply the appropriate rules, frequently becoming confused by similar but distinct regulations".
23. **Exceptions force auxiliary names.** A comment in the Catala section 121 source: "Here we could want to get rid of the '_uncapped' version of the variable. But in the current semantics we can't do that because we don't allow for recursion." (catala-examples, `us_tax_code/section_121.catala_en`.)

## 5. Downloadable datasets and benchmarks

No dataset pairing natural-language business rules with rule-engine code (DRL, BAL, EPL) was found. What exists:

| Resource | What it contains | URL | Licence (as stated) | Use here |
|---|---|---|---|---|
| Drools examples (kiegroup/drools, branch 7.x, `drools-examples`) | About 90 `.drl`/`.dsl`/`.dslr` files: Pet Store, Honest Politician, Fire, Banking, Golf, State, Sudoku, Fibonacci, backward chaining, bus pass (TMS), birds fly (defeasible), games, plus the Waltz benchmarks | https://github.com/kiegroup/drools/tree/7.x/drools-examples | Apache-2.0 (file headers and GitHub metadata) | Rule code with comments describing intent; no parallel English |
| Logical English knowledge bases (`kb/`) | Dozens of `.le` / `.pl` files of rules in Logical English with scenarios and queries (citizenship, loan agreement, ISDA, capital gains, statutory residence, ...) | https://github.com/LogicalContracts/LogicalEnglish | Apache-2.0 (GitHub metadata) | Controlled-English rules with executable tests; closest thing to a CNL rule corpus |
| catala-examples | Statutes interleaved with Catala code: US tax code sections 121 and 132, NSW community gaming, with tests | https://github.com/CatalaLang/catala-examples | Apache-2.0 (GitHub metadata) | Legal text paired with formal rules, paragraph by paragraph |
| SBVR 1.2 Annex G (EU-Rent) | A full vocabulary and several dozen rule statements, each with synonymous restatements and supporting fact types | https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf | OMG specification terms (not checked in detail) | Paraphrase sets for the same rule |
| Esper solution patterns | Several dozen "How do I ...?" requirements in prose, each with EPL | https://www.espertech.com/esper/solution-patterns/ | No licence stated on the page read | De facto NL-to-EPL pairs for CEP |
| RuleArena | Benchmark of rule-guided reasoning over airline baggage fees, NBA transactions and tax rules; data and code | https://github.com/SkyRiver-2000/RuleArena (paper arXiv 2412.08972) | MIT (GitHub metadata) | Real regulation text plus cases; tests rule application, not rule authoring |
| NL2TL | README states a dataset of NL / temporal-logic pairs (the paper search result says 28K pairs) on Google Drive | https://github.com/yongchao98/NL2TL | No SPDX licence; README: "This project can only be commercially used under our permission." | NL to STL/LTL with time intervals |
| nl2spec | NL to temporal-logic translation framework with datasets | https://github.com/realChrisHahn2/nl2spec | MIT (GitHub metadata); README not retrieved | Requirements to LTL |
| IBM nl2ltl | Library translating utterances to LTLf via Declare templates (e.g. "Eventually send me a Slack after receiving a Gmail") | https://github.com/IBM/nl2ltl | MIT (GitHub metadata) | A tool, not a dataset; shows template-based temporal patterns |
| VLTL-Bench | "four unique state spaces and thousands of diverse natural language specifications and corresponding formal specifications in temporal logic", with traces | arXiv 2507.00877 (repository not located) | Not determined | NL to LTL with verification |
| DEONTICBENCH | 6,232 tasks over US federal taxes, airline baggage policies, immigration and housing law, with an optional Prolog workflow | arXiv 2604.04443 (abstract only; repository not located) | Not determined | Statute to executable-rule translation |

## 6. Sources

"Full" means the whole page text was retrieved and searched locally; "partial" means selected sections were read; "snippet" means only a search-result summary was seen. IBM pages were retrieved through the documentation content endpoint (`https://www.ibm.com/docs/api/v1/content/<same path>`), which serves the same topic text as the public page listed.

**IBM**
- https://public.dhe.ibm.com/software/websphere/dmanager/PDF/87/odm_dserver_rules_gs_ibmbook.pdf - ODM 8.7 Getting Started (Miniloan). PDF converted to text; partial (rule examples only).
- https://www.ibm.com/docs/en/SSQP76_8.9.0/com.ibm.odm.dserver.rules.designer.author/authoring_topics/tsk_auto_variables_set_up.html - automatic variables. Full.
- https://www.ibm.com/docs/en/SSQP76_8.8.1/com.ibm.odm.dserver.rules.samples/designer_smp_topics/smp_rd_authbalcollections_det.html - BAL collections sample. Partial (assignment tables).
- https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.develop/authoring_logic_topics/con_brules_basics.html - how business rules work. Full.
- https://www.ibm.com/docs/en/SSZGQX/com.ibm.ads.ref/rule_language_topics/ - pages `ref_lang_all_objects`, `ref_lang_at_least_number_objects`, `ref_lang_at_least_one_object`, `ref_lang_attribute_of_list`, `ref_lang_in_list`, `ref_lang_the_number_of_objects`, `ref_lang_there_is_no_object`, `ref_lang_there_are_number_objects`, `ref_lang_none_of_the_conditions`, `ref_lang_is_defined_undefined`, `ref_structure_condition` (.html). Full, each.
- https://www.ibm.com/docs/en/SSYHZ8_23.0.1/com.ibm.ads.ref/rule_language_topics/ref_language_container.html - rule language overview. Full.
- https://www.ibm.com/docs/en/SSQP76_8.9.2/com.ibm.odm.itoa.develop/topics/ - Decision Server Insights pages `con_write_def_rule_variables`, `con_write_rule_var_types`, `con_write_add_definitions`, `con_write_time_rules`, `con_multiple_events`, `con_local_agg_in_rules`, `con_global_queries_in_rules`, `con_schedule_rule`, `con_event_proc`, `con_detect_missing_events`, `con_when_has_occured`, `con_time_compare_points`, `con_time_compare_point_duration`, `con_time_compare_periods`, `con_time_compare_units` (.html). Read from the top of each page; the tails of `con_local_agg_in_rules`, `con_multiple_events` and `con_time_compare_units` were not read.
- https://dba.ideas.ibm.com/ideas/ADS-I-62 - "Extend BAL" idea. Full.

**Drools**
- https://github.com/kiegroup/drools/tree/7.x/drools-examples/src/main/resources/org/drools - raw files read in full: `examples/backwardchaining/BC-Example.drl`, `banking/Example6.drl`, `buspass/jtms/BusPassJTMS.drl`, `cashflow/CashFlow.drl`, `fire/logical/FireLogical.drl`, `golfing/golf.drl`, `honestpolitician/HonestPolitician.drl`, `shopping/Shopping.drl`, `state/salience/StateExampleUsingSalience.drl`, `troubleticket/TroubleTicket.drl`, `troubleticketWithDSL/TroubleTicketWithDSL.dslr`, `troubleticketWithDSL/ticketing.dsl`, `fibonacci/Fibonacci.drl`, `birdsfly/fly.drl`, `games/adventures/Queries.drl`. Partial: `petstore/PetStore.drl`, `sudoku/sudoku.drl`, `diagnostics/CarWontStart.drl`. Downloaded but not used: `fire/simple/Fire.drl`, `buspass/good/BusPassGood.drl`, `games/wumpus/server/sensorArray.drl`, `games/pong/collision.drl`.
- https://docs.drools.org/8.44.0.Final/drools-docs/drools/language-reference/index.html - DRL language reference. Partial (operators, exists/not/forall/accumulate/groupby/collect, DSL, example rules).
- https://docs.drools.org/8.44.0.Final/drools-docs/drools/rule-engine/index.html - rule engine: inference, truth maintenance, CEP. Partial.
- https://docs.drools.org/8.44.0.Final/drools-docs/drools/DMN/index.html - DMN and FEEL, flight rebooking model XML. Partial.

**CEP**
- https://esper.espertech.com/release-8.9.0/reference-esper/html/event_patterns.html - Esper patterns chapter. Partial (all pattern examples scanned; surrounding prose for the ones quoted).
- https://esper.espertech.com/release-8.9.0/reference-esper/html/match-recognize.html - match_recognize chapter. Partial.
- https://www.espertech.com/esper/solution-patterns/ (redirects to `/esper-parent/solution-patterns/`) - solution patterns. Partial: headings for the whole page, about fifteen sections in full.
- https://siddhi.io/en/v5.1/docs/query-guide/ - Siddhi query guide. Partial (pattern and sequence sections).
- https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/libs/cep/ - Flink CEP. Partial.
- https://nightlies.apache.org/flink/flink-docs-release-1.20/docs/try-flink/datastream/ - Flink fraud detection walkthrough. Partial (rule statements).

**Standards and controlled languages**
- https://www.omg.org/spec/SBVR/1.2/PDF/changebar - SBVR 1.2 specification with change bars. PDF converted to text; partial (rule examples, modality tables, Structured English keywords).
- https://www.omg.org/cgi-bin/doc?formal/13-11-08.pdf - SBVR 1.2 Annex G, EU-Rent. PDF converted to text; partial (rule sets G.7).
- https://www.omg.org/spec/SBVR/1.2 - specification landing page. Full (for document links).
- https://kdmanalytics.com/sbvr/rules.pdf and https://www.w3.org/2005/rules/wg/wiki/UCR/Managing_Inter-Organizational_Business_Policies_and_Practices_-_Original.html - downloaded; not used (snippet-level only).
- https://www.brcommunity.com/articles.php?id=b472 (RuleSpeak sentence forms), `id=b286b` (RuleSpeak notation), `id=c134` (disambiguation), `id=b588` (if-then Q&A). Partial, each.
- https://docs.camunda.io/docs/components/modeler/feel/language-guide/feel-list-expressions/ , `/feel-temporal-expressions/` , `/feel-control-flow/` , `/feel-context-expressions/` - Camunda FEEL guide. Full for list and control flow; partial for temporal; context page not used.
- https://docs.camunda.io/docs/components/modeler/dmn/decision-table-hit-policy/ - DMN hit policies. Partial.
- http://attempto.ifi.uzh.ch/site/docs/ace_nutshell.html - ACE in a Nutshell. Partial (up to imperative sentences).
- https://github.com/LogicalContracts/LogicalEnglish/tree/main/kb - raw files `0_citizenship.pl`, `a_family_example.pl`, `012_subsets.le` (full); `7_loan_agreement.pl`, `4_affiliates.le`, `010_isda_agreement.pl` (partial).
- https://github.com/CatalaLang/catala-examples - raw files `us_tax_code/section_121.catala_en` (partial), `NSW_community_gaming/nsw_art_union.catala_en` (partial), `us_tax_code/section_132.catala_en` (downloaded, not used).
- https://docs.oracle.com/html/E79061_01/Content/Reference/Rule%20function%20examples/Entity_and_relationship_functions.htm - OPA entity and relationship functions. Partial (most rows).
- https://docs.oracle.com/html/E79061_01/Content/Rules%20using%20entity%20instances/Use_an_entity%20_or_relationship_in_a_rule.htm and https://docs.oracle.com/html/E79061_01/Content/Writing%20rules/What_is_a_rule.htm - OPA. Partial.
- https://documentation.progress.com/output/Corticon/5.6.1/html/corticon/test-yourself-answers-3a-collections.html - Corticon collections answers. Full.
- https://docs.progress.com/bundle/corticon-rule-modeling/page/A-basic-collection-operator.html - downloaded, not used.
- https://github.com/j-easy/easy-rules/blob/master/README.md - Easy Rules README. Partial. Read; its only rule example (a single comparison) was not kept in the corpus.

**Academic and datasets**
- https://aclanthology.org/J14-1005.pdf - Kuhn, "A Survey and Classification of Controlled Natural Languages". PDF converted to text; partial (SBVR and RuleSpeak entries).
- https://arxiv.org/abs/1211.3643 - Kuhn, grammar for predictive editors. Abstract only.
- https://arxiv.org/abs/2406.06835 - "Large language models for generating rules, yay or nay?". Abstract only.
- https://arxiv.org/abs/2412.08972 and https://github.com/SkyRiver-2000/RuleArena - RuleArena. Abstract and README.
- https://arxiv.org/abs/2511.14813 - DEVAL. Abstract only (turned out not to be about business rules; not used).
- https://pure.uva.nl/ws/files/201121899/24-LLM4CEP.pdf - LLM4CEP poster, DEBS 2024. PDF; abstract only.
- https://arxiv.org/abs/2507.00877 - VLTL-Bench. Abstract only.
- https://arxiv.org/abs/2604.04443 - DEONTICBENCH. Abstract only.
- https://github.com/yongchao98/NL2TL - README. Partial.
- https://github.com/IBM/nl2ltl - README. Partial.
- https://github.com/realChrisHahn2/nl2spec - GitHub repository metadata only (README fetch failed).
- https://www.scitepress.org/PublishedPapers/2017/62164/pdf/index.html - "Towards Automated Generation of Regulation Rule Bases using MDA". Downloaded, not read.

**Not found or not accessible**
- IBM ODM classic "Business Action Language reference" topics for Rule Designer (definitions / quantifiers pages) were not located by URL; the BAL examples here come from Automation Decision Services and Decision Server Insights, which document the same language family. No ODM decision-table cell example was retrieved.
- Oracle pages "Extend the For, For All and Exists functions" and "Remove ambiguity when reasoning about more than one instance of the same entity": guessed URLs returned 404; only their titles, as linked from the function reference, were seen.
- `setgetweb.com` mirror of IBM BPM BAL overview: site suspended.
- Attempto `ace_rules.html` (AceRules): 404.
- Camunda `feel-scala` raw Markdown: 404 (the published docs site was used instead).
- Catala tutorial file in the main repository: 404 (catala-examples used instead).
- Not retrieved at all: FICO Blaze Advisor SRL, InRule, OpenRules, Blawx, LegalRuleML, OMG PRR, classic JRules/ILOG documentation, Drools Honest Politician/Pet Store narrative documentation, and any fraud-pattern catalogue beyond the Esper and Flink pages.
- No paper or dataset was found that evaluates natural language to Drools DRL, to IBM BAL, or to Esper EPL / Flink CEP with a released benchmark. Searches surfaced only snippets for SBVR-to-rule-engine transformation papers; none was read.
