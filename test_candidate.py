def test_agent_starts_with_workspace():
    from pathlib import Path
    assert Path('workspace').exists()
