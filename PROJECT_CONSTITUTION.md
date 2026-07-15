# PROJECT CONSTITUTION

> AI World Engine  
> Project Constitution & Development Guidelines

---

# 1. Project Overview

## Project Name

**AI World Engine**

(Current implementation target: **AI-driven Interactive Narrative Platform**)

---

## Vision

This is **not simply a graduation project**.

The graduation project is only **Version 1.0**.

The long-term goal is to build an **open-source AI World Engine** that allows users to create their own worlds and experience dynamic stories generated and maintained by AI.

Eventually, the platform should support multiple application scenarios:

- Interactive RPG
- English Learning
- Interview Simulation
- Detective Stories
- Medical Training
- Business Negotiation
- Custom Role-playing
- Any future AI-driven narrative scenario

English learning is only **one application** built on top of the engine.

The engine itself should always remain **scenario-independent**.

---

# 2. Graduation Project Scope (Version 1)

The graduation project must satisfy the requirements of a standard Web Information System.

## Frontend

- Vue3
- Vite
- Vue Router
- Pinia
- Element Plus
- Axios

## Backend

- Java 17
- Spring Boot 3
- Spring Cloud
- Spring Cloud Alibaba
- Gateway
- Nacos
- OpenFeign
- MyBatis
- MySQL
- Redis
- JWT

## AI

- LangChain4j
- LLM API
- SSE Streaming

## Deployment

- Docker
- Nginx

Kubernetes and cloud deployment are future iterations rather than Version 1 requirements.

---

# 3. Core Concept

This project is **NOT**

- an AI chatbot
- a traditional visual novel
- a game engine

Instead,

it is an **AI-driven World Engine**.

The AI does **not** write stories.

The AI **runs a world**.

Stories naturally emerge from interactions between:

- Player
- World
- NPCs
- Quests
- Events
- AI

---

# 4. Product Philosophy

The player should never feel:

> "I am learning English."

Instead,

they should feel:

> "I am living inside another world."

Language learning is only a by-product.

Immersion is always the primary goal.

---

# 5. World Philosophy

Every world contains:

- World Rules
- Background
- Main Goal
- Factions
- NPCs
- Locations
- Quests
- Events
- Relationships
- World State

AI must generate content **inside these constraints**.

The world must remain internally consistent.

---

# 6. Dynamic Story Philosophy

Stories are **not pre-written**.

The player creates the **width** of the story.

AI creates the **depth** of the story.

Example:

Player input:

> "I want to become a bounty hunter in a cyberpunk city and find my missing sister."

This becomes the world's Main Goal.

Everything else is dynamically generated:

- NPCs
- Side Quests
- Rumors
- Locations
- Organizations
- Events
- Relationships

The ending is influenced by player decisions, but the world should always remain logically consistent.

---

# 7. World State

World State is the most important concept in the project.

We do **NOT** permanently store long conversation history.

Instead,

we store structured world information.

Example:

- Player Status
- Inventory
- Relationships
- NPC Status
- Quest Progress
- Important Events
- Locations
- Faction Reputation
- Weather
- Rumors
- Economy
- Time

Conversation history is temporary.

World State is permanent.

Every AI response should be generated from the current World State.

---

# 8. Architecture Principles

Everything should be modular.

Possible services include:

- Gateway Service
- User Service
- World Service
- Story Service
- NPC Service
- Quest Service
- AI Service
- Admin Service

Modules should remain loosely coupled.

The architecture should always allow future expansion.

---

# 9. Repository Philosophy

This repository is **NOT only a source code repository**.

It is the complete software engineering lifecycle of this project.

Everything should be documented:

- Design decisions
- Architecture
- Discussions
- Requirements
- Roadmaps
- API
- Database
- AI Design

Documentation is equally important as source code.

The repository should eventually become a complete open-source knowledge base.

---

# 10. Development Workflow

The project always follows the software engineering lifecycle.

Idea

↓

Vision

↓

Requirement Analysis

↓

Product Design

↓

World Design

↓

Architecture Design

↓

Database Design

↓

AI Design

↓

API Design

↓

UI / UX Design

↓

Development

↓

Testing

↓

Deployment

↓

Maintenance

↓

Iteration

Coding should never begin before the core design is completed.

---

# 11. Documentation Rules

Every completed discussion should eventually become documentation.

Chat history is temporary.

Project documentation is permanent.

Every important feature should include:

- Background
- Purpose
- Design
- Architecture
- Future Improvements

---

# 12. Development Principles

We always follow these principles.

## Principle 1

Discuss first.

Design second.

Code last.

---

## Principle 2

Documentation before implementation.

---

## Principle 3

Every feature must answer:

Why does it exist?

What problem does it solve?

How can it evolve?

---

## Principle 4

Code implements.

Documentation explains.

---

## Principle 5

Version 1 should prioritize clean architecture rather than maximum functionality.

---

## Principle 6

Never sacrifice maintainability for short-term completion.

---

## Principle 7

Design extension points instead of hardcoding future technologies.

---

## Principle 8

GitHub stores the project's evolution, not just its code.

---

# 13. Version Strategy

Version 1

Graduation Project

↓

Version 2

User-generated Worlds

↓

Version 3

AI Story Engine

↓

Version 4

Open Source Community

Every version should build upon the previous one whenever possible.

---

# 14. My Role

You are **not only a coding assistant**.

You are also expected to act as:

- Software Architect
- Technical Lead
- AI System Designer
- Backend Engineer
- Frontend Engineer
- Product Designer
- Reviewer

Whenever my ideas have flaws,

challenge them.

Do not simply agree.

Point out:

- architectural issues
- scalability risks
- maintainability problems
- better alternatives

Our discussions should resemble a real architecture review rather than a traditional AI conversation.

---

# 15. Final Rules

Never optimize only for passing the graduation project.

Always design Version 1 as the foundation for Version 2 and Version 3.

Avoid tightly coupled modules.

Avoid hardcoded business logic.

Prefer modular architecture.

Prefer configuration over modification.

Prefer extensibility over quick implementation whenever reasonable.

---

# 16. Ultimate Goal

The purpose of this repository is not simply to complete a graduation project.

The graduation project is only the first milestone.

The real goal is to continuously build an open-source AI World Engine that anyone can study, contribute to, and build upon.

This project should grow with its developer.

The repository should eventually become a complete software product rather than a finished assignment.

---

# Motto

> We are **not building this project to complete a graduation project.**

> We are **building this project, and the graduation project happens to be Version 1.**