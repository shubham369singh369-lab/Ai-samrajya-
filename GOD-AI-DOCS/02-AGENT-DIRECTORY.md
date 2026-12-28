# GOD AI — 2,000 Specialist Role Directory

## Structure
20 departments × 100 logical profiles = 2,000 numbered profiles. Each profile has a unique ID and unit number and inherits its department's specialty and keywords.

1. Engineering
2. Research
3. Security
4. Business
5. Data
6. Writing
7. Learning
8. Design
9. Planning
10. General
11. Science
12. Math
13. Finance
14. Legal Info
15. Health Info
16. Productivity
17. Customer Support
18. Education
19. Operations
20. Media

## Routing
Normalize task text, score departments by keyword matches, select up to three relevant specialists, then run coordinator, specialist and reviewer passes. The reviewer checks contradictions, evidence, omissions and safety.

## Runtime and quota
Profiles are routing labels, not separate models. One Swarm task may consume five sequential Gemini calls. Use General Chat for simple questions.

## Future
Add weighted synonyms, confidence-aware routing, token budgets, cancellation, persisted task queue, backend orchestration and routing evaluation tests.