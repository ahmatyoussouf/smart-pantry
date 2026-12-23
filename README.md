# SmartPantry

A Java desktop application that tracks the food you have at home and recommends meals that use it before it expires. It runs offline and explains every recommendation.

**My part:** responsible for the Java application in a team of 4. Object-Oriented Programming course, University of Dubai, Fall 2026.

![Main menu](screenshots/main-menu.png)

## What it does

- Reads a shopping list typed in normal English, including small spelling mistakes, and adds the items to the pantry
- Filters recipes by diet, allergies and kitchen equipment
- Ranks the remaining recipes by ingredient match, items close to expiry, cooking time and skill level
- Suggests ingredient substitutions and builds a shopping list

The recommendations come from written rules and scoring, not from a machine learning model.

## How it is built

| Package | Job |
|---|---|
| `app` | Starts the program (`app.Main`) |
| `model` | Ingredients, recipes, user preferences |
| `service` | Recommendation engine, text recognition, pantry and shopping list logic |
| `data` | Reads and writes the CSV files |
| `ui` | 10 Swing windows |

Data: 17 recipes, 52 known ingredients and 40 substitutions, stored as CSV files in `data/`.

## Run it

1. Install Java 8 and NetBeans.
2. In NetBeans, choose **File > Open Project**, select this folder and press **F6**. The main class is `app.Main`.

Or from a terminal (macOS, Linux or Git Bash):

```bash
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
cp -r src/main/resources/* out/
java -cp out app.Main
```

Run the 17 self-tests from the **Self-Tests** window or with `java -cp out service.SelfTestRunner`.

![Class diagram](docs/SmartPantry_UML.png)
