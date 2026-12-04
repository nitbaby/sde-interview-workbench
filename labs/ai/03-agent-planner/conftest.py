import os
import sys

here = os.path.dirname(__file__)
sys.path.insert(0, here)
sys.path.insert(0, os.path.join(here, "..", "01-tool-use"))  # reuse lab 01's tools/agent/fake_model
