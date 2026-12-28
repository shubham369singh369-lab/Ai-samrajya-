# GOD AI — 2,000 Specialist Role Directory

## Structure
20 departments × 100 logical profiles = 2,000 numbered profiles. Each profile has a unique ID and unit number and inherits its department's specialty and keyword map.

Departments:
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
20. Future expansion reserved in the design plan

## Routing flow
1. Normalize task text for keyword matching.
2. Score departments by matched keywords.
3. Select up to three relevant department profiles.
4. Coordinator creates goal, constraints and plan.
5. Specialists contribute findings using prior notes.
6. Reviewer checks contradictions, evidence, omissions and safety.

## Runtime and quota
Profiles are routing labels, not independent models. One Swarm request can consume up to five sequential Gemini calls. Use General Chat for simple questions and Swarm for complex work.

## Next improvements
Weighted multilingual synonyms, confidence-aware routing, token budgets, cancellation, persisted task queue, backend orchestration and routing evaluation tests.