# Instructions for the AI agent

## Source of truth

- `SPEC.md` in the root of the repository is the only source of truth about the product: roles, domain model, rules,
  user stories, tech stack and constraints.
- The implementation must follow `SPEC.md`. Everything that is not in it is out of scope (see the section "Out of
  scope").

## Changes to SPEC.md

- The agent does not change `SPEC.md` by itself. Only the developer (operator) can change it, or the agent can do it
  with the developer's clear approval in the chat.
- If the code and the specification do not match, or the specification is unclear or has no answer, the agent stops and
  asks the developer. The agent does not change the specification to fit the code and does not invent an answer.
- After an approved change, `SPEC.md` is updated together with the code in one commit.

## Technologies

All technologies and constraints of the project are described in the section "5. Tech stack & constraints" of
[SPEC.md](SPEC.md). The agent uses only them: Java 25 (LTS), Spring Boot 4.x, Spring MVC + Thymeleaf, Spring Data JPA,
Spring Security, Flyway, PostgreSQL (Docker Compose), Bootstrap 5, Maven. Other libraries and frameworks are added only
after agreement with the developer.
