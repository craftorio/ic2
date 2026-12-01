import json
from pathlib import Path
import unittest


class IronScaffoldRecipeTest(unittest.TestCase):
    def test_six_plates_and_three_fences_make_sixteen_scaffolds(self):
        path = Path(__file__).resolve().parents[2] / "main/resources/data/ic2/recipes/shaped/iron_scaffold.json"
        recipe = json.loads(path.read_text(encoding="utf-8"))
        self.assertEqual("ic2:shaped", recipe["type"])
        grid = [[recipe["key"][cell]["item"] for cell in row] for row in recipe["pattern"]]
        self.assertEqual([
            ["ic2:iron_plate"] * 3,
            ["ic2:iron_fence"] * 3,
            ["ic2:iron_plate"] * 3,
        ], grid)
        self.assertEqual({"item": "ic2:iron_scaffold", "count": 16}, recipe["result"])


if __name__ == "__main__":
    unittest.main()
