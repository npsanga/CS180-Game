# Decisions
Nathan Sanga

Twist: I will have a high-score table with the 10 lowest times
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
| Two kinds of oponents         | L/R enemy, spinning hazard (for now)|
| Three kinds of things         | Wall, checkpoint, end               |
| Three stages                  | 3 levels (at least)                 |
| Animation                     | Player & enemy direction            |
| Twist                         | High score table                    |   