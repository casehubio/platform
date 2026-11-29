# Data model: people

A small household / employment model for the ambiguity and normalisation probes. Several property names and state words are deliberately shared between types (`age` on Person and Pet; `status` on Person and Company; `brown` as a hair colour, an eye colour and a pet colour; `black` as a hair colour and a pet colour), and several are deliberately exclusive to one type (`white` is only a pet colour; `blue` and `green` are only eye colours; `blond`, `red` and `grey` are only hair colours; only a Person has a height; only a Company has a size).

## Entities

- **Person**: name (text), hair colour (brown | black | blond | red | grey), eye colour (brown | blue | green), age (number), height (number), status (active | inactive), pets (list of Pet), employer (Company)
- **Pet**: name (text), kind (dog | cat | bird), colour (brown | black | white), age (number), owner (Person)
- **Company**: name (text), size (number), status (active | inactive), employees (list of Person)

Naming property: name — on Person, Pet and Company. A proper name in a sentence ("Mark", "Rex", "Acme") stands for a thing whose name is that text; the name alone does not say which type the thing is.

Units: age is in years; height is in centimetres; size is a head count.

A pet has exactly one owner and a person has at most one employer (both are single-valued properties, not lists).

## Actions

- `notify <Person> about <thing>`
- `flag <thing> for review`
