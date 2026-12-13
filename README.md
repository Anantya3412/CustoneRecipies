# CloverSMP CustomRecipes

Paper plugin for Minecraft 1.21.11 / Java 21.

## Commands
- `/recipes` or `/recipies` — open the recipe browser.
- `/recipycreate` — open the recipe editor (OP by default).
- `/customrecipes list` — list saved recipes (OP).
- `/customrecipes reload` — reload `plugins/CloverSMP-CustomRecipes/recipes.yml` (OP).

## Recipe browser
The browser shows saved recipe outputs. Click an output to see the 3x3 ingredient layout and result.

## Recipe editor
The editor uses a 54-slot inventory. Put ingredients in the 3x3 crafting area and the output in the result slot. Use Save Recipe to save and register it. Use Clear Grid or Cancel as needed. The editor stores recipes in `recipes.yml` and registers them as shaped crafting recipes. Ingredient amounts are not used as crafting requirements; each occupied slot requires one item of the selected material.

## Build on GitHub
1. Create a new GitHub repository.
2. Upload all files and folders from this project (including `.github/workflows/build.yml`).
3. Open the **Actions** tab and select **Build CloverSMP CustomRecipes**.
4. Wait for the workflow to finish successfully.
5. Open the completed workflow run, download the `CloverSMP-CustomRecipes` artifact, and extract the JAR.
6. Put the JAR in your server's `plugins` folder and restart the server.

Requires Paper 1.21.11 and Java 21.
