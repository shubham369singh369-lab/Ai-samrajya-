# EVOLVE AI v1.2 — Brain + Memory

Independent Python coding-agent starter with an offline task planner, persistent
local notes, candidate code generation through an OpenAI-compatible API, and
basic static inspection.

## What works offline
- Task planning checklist.
- Save and search local memory notes.
- Run the project's own tests.
- Review improvement history.

## What requires an AI model
Code generation requires a compatible model endpoint and API key. This package
does not contain a model, and does not promise free/unlimited inference. For
offline generation, configure `api_base` and `model` for a locally hosted
OpenAI-compatible model server.

## Setup
1. Install Python 3.10+.
2. Install dependency: `python -m pip install -r requirements.txt`
3. Copy `config.example.json` to `config.json` and set the model details.
4. Set the key as the environment variable named in `api_key_env`.
5. Run `python main.py`.

## Safety and test meaning
Generated code is saved only under `workspace/` and is not automatically run or
installed. `inspect_candidate` is a basic AST denylist, not a secure sandbox.
The repeated tests validate EVOLVE AI's own core, not the correctness or safety
of the generated candidate. Review candidate files before using them.
