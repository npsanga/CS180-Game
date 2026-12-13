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

### Entry 1 — Basic Menu
Prompt(s): Create a basic menu screen using java swing with a play button and a title. Put the title on the top half and the play button on the bottom half. Use .png files as placeholders for both the button and the title.
Result: ACCEPTED diff (+77 lines) - Added a basic Swing Menu (Grid Layout) with title and a button. It added an action listener for the play button that for now prints "Play clicked!".
Verified by: Ran Main.java and saw that there was a title placeholder and a button placeholder and when I clicked the button, I saw "Play clicked!" in the terminal.
Went wrong: Nothing

### Entry 2 — Player Movement
Prompt(s): Add a player sprite, a square for now, again placeholding with a png file for the character art, and make it so that it moves with the arrow keys.
Result: ACCEPTED diff (+123 -3) - Added basic rendering for the player in the form of a BufferedImage reading in a png file of the player. Added basic input handling using a key listener, key events, and key codes.
Verified by: Ran Main.java and in the Game Screen I was able to move the player with the arrow keys.
Went wrong: Nothing

### Entry 3 — Level Collisions
Prompt(s): Make a level sprite, and make it so that each level is accessible by level[number].png (up to 3 for now) and add a placeholder for those and then make it so that if the player touches the level they go back to the top left corner of the screen.
Prompt 2: Don't change the existing movement script.
Prompt 3: Make it so that its a collision of the player touches the level sprite. I will not have dark vs. light pixels. instead, I will have a background sprite for all levels.
Result: REJECTED first diff (+121 -30) - It rewrote the movement code without me asking it to, citing that it wanted to perform a pre-check on the player before a collision. 
(Prompt 2) REJECTED second diff (+73 -1) - It wrote collision by making it so that the player lived or died based on the color of the pixels rather than if the player is touching the level itself. 
(Prompt 3) ACCEPTED (+74 -2) - rewrote using a method that checks if the player touches the level based on whether the player's corners are touching the level.
Verified by: ran Main.java, ran the player into the wall, and it went back to the top corner of the screen as expected.
Went wrong: Spec gaps; I didn't specify not to change the movement script nor how I wanted the collision script implemented. I reprompted with the above prompts to have it implement it how I wanted it to.

### Entry 4 — Adding Enemies
Prompt(s): Now add an "enemy sprite", make a placeholder for it as a square, like the player, and make it so that it has a "start x" and "start y" and "end x" and "end y" and make it so that during the game it moves between those two. Additionally, make it so that there can be multiple of said enemies and so that there can somehow be multiple placed per level.
Result: ACCEPTED diff (+130) - Implemented an enemy class with a given StartX, startY, endX, endY, and speed, and added a method (update) that moves the enemy based on those fields, its current position, and its current direction. It also added a few example enemies.
Verified by: Ran Main.java and saw enemies across the screen as intended. The enemies were moving from one spot to another as intended as well.
Went wrong: Nothing

### Entry 5 — Goal Item
Prompt(s): Now add an item at the bottom right that, using the same placeholder technique as in the past, and make it so that when it is hit by the player, it goes to the next level and sends the player back to the start position.
Result: ACCEPTED diff (+81) - Added a Goal Item class along with implementing a nextLevel() method that brings the player to the next level if they collide with the goal. Additionally, it refactored GamePanel so that it draws all of the parts of the levels and loads all of them. 
Verified by: Ran Main.java and saw an item at the bottom. When I touched it with the player, I was transported to the next level.
Went wrong: Nothing

### Entry 6 — High Score System
Prompt(s): Ok now add a system at the end that will end up having the top 10 scores on it. For now, just make it so that if the time would be in the top 10, prompt the user for a username and add it to the top 10.
Prompt 2: Ok the high score message pops up a little too soon. Make it wait a bit so the user isn't still pressing a key when it pops up.
Result: ACCEPTED diff (+114) - Added a High Score Table class that stores the top 10 high scores in a file and is able to both save and load the file to and from its given path. (Prompt 2) ACCEPTED diff (+12 -1) added a method that made it wait for 1200 ms before prompting the user.
Verified by: ran Main.java, got to the last level and completed it. I was then prompted to enter a high score. I looked at the file and my name and time were stored. However, when I ran it, I noticed the prompt came up too soon for my liking. After reprompting I ran it again and it had a noticable delay, which was what I had wanted.
Went wrong: Spec gap; I didn't specify when the prompt should show up, so I should've been more specific. I reprompted with the above prompt, asking it to add a delay. 

### Entry 7 — High Score Display
Prompt(s): Now, add a view highscores button placeholder and make it so that if the player clicks it, it goes to another screen with the highscores displayed, make it so there's a back arrow that brings you back to the win screen.
Result: ACCEPTED diff 1 (+112) - Added a High Scores Screen panel that displays the high scores using the buildScoreList() method that goes row by row and draws each name and time along with drawing the top 3 in gold instead of white.
ACCEPTED diff 2 (+29) - Added a view highscores button placeholder that brings the user to the high score screen and a back arrow placeholder that brings the user back to the win screen, both using action listeners
Verified by: ran Main.java, I was able to traverse between the high scores screen and the win screen and I saw my name and my time on the screen.
Went wrong: Nothing


