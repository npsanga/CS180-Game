# Decisions
Nathan Sanga

Twist: I will have a high-score table with the 10 lowest times

This is the correct size as it "does real work behind the scenes" and was listed as an example twist.
The tests check that it works as desired (Only highscores that are faster than the current top 10 lead the game to prompt you for your username and add your score, it lists scores in order from fastest to slowest, any time will be added if there is room in the table, etc.).
It also required two steps; one for creating the file saving and prompting the user for their username, and one for creating the display and menu for it.


Game: memory maze game

| #   | Step                           | Oracle     |
| --- | ------------------------------ | ---------- |
|  1  | Menu                           | eyes       |
|  2  | Player movement                | run        |
|  3  | Player collisions with level   | run + test |
|  4  | Enemy movement                 | run + eyes |
|  5  | Player collisions with enemies | run + test |
|  6  | Player reaches goal -> next lvl| run + test |
|  7  | Second enemy type (rotates)    | run + eyes |
|  9  | Player animation               | eyes       |
|  10 | Enemy animation                | eyes       |
|  8  | Checkpoints spawn player there | run + test |
|  11 | Winning -> end screen          | run + test |
|  12 | Save high score to file        | run + test |
|  13 | Load and display highscores    | run + test |

| Requirement                   | Where to see it                     |
| ----------------------------- | ----------------------------------- |
| Two kinds of oponents         | Basic enemy (moves from one spot to another), spinning hazard|
| Three kinds of things         | Walls, checkpoint, goal              |
| Three stages                  | 3 levels ("N" to go to the next level)|
| Animation                     | Player eyes & enemy switches direction|
| Twist                         | High score table (Prompted to add a high score after winning if fast enough) (Can view highscores with the button on the win screen)|

### Entry 1 — <Basic Menu>
Prompt(s):   Create a basic menu screen using java swing with a play button and a title. Put the title on the top half and the play button on the bottom half. Use .png files as placeholders for both the button and the title.
Result:      ACCEPTED diff - Added a basic Swing Menu (Grid Layout) with an action listener for the play button
Verified by: Ran Main.java and saw that there was a title placeholder and a button placeholder
Went wrong:  Nothing

### Entry 2 — <Player Movement>
Prompt(s):   Add a player sprite, a square for now, again placeholding with a png file for the character art, and make it so that it moves with the arrow keys.
Result:      ACCEPTED 
Verified by: Ran Main.java and saw that there was a title placeholder and a button placeholder
Went wrong:  Nothing

### Entry 2 — <Level Collisions>
Prompt(s):   Make a level sprite, and make it so that each level is accessible by level[number].png (up to 3 for now) and add a placeholder for those and then make it so that if the player touches the level they go back to the top left corner of the screen.
Result:      DENIED 
Verified by: 
Went wrong: Nothing



Now add an "enemy sprite", make a placeholder for it as a square, like the player, and make it so that it has a "start x" and "start y" and "end x" and "end y" and make it so that during the game it moves between those two. Additionally, make it so that there can be multiple of said enemies and so that there can somehow be multiple placed per level.
