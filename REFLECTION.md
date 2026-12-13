# Reflection
The messiest entry for me was the third one, where I added level collisions with the player.

My first prompt was: 
Make a level sprite, and make it so that each level is accessible by level[number].png (up to 3 for now) and add a placeholder for those and then make it so that if the player touches the level they go back to the top left corner of the screen.

ZooCode rewrote the player movement script from
```java
if (dx != 0 && dy != 0) {
    final double diagonalFactor = 1.0 / Math.sqrt(2.0);
        playerX += dx * speed * diagonalFactor;
        playerY += dy * speed * diagonalFactor;
    } else {
        playerX += dx * speed;
        playerY += dy * speed;
    }
```
to
```java
double moveX = dx;
double moveY = dy;
if (dx != 0 && dy != 0) {
    final double diagonalFactor = 1.0 / Math.sqrt(2.0);
    moveX *= diagonalFactor;
    moveY *= diagonalFactor;
}
double newX = playerX + moveX * speed;
double newY = playerY + moveY * speed;
//...
if (collidesWithWall(newX, newY)) {
    resetPlayer();
} else {
    playerX = newX;
    playerY = newY;
}
```
Failure: I did not ask it to change the movement script. 
In retrospect I should've kept it, I just didn't understand why it did that at the time. 
I then reprompted:
Don't change the existing movement script.

It then rewrote it using the old player movement and produced the following collision detection:
```java
int rgb = levelImage.getRGB(px, py);
int brightness = (((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF)) / 3;
if (brightness < 128) {   // dark pixel == wall
    return true;
}
return false;
```
Failure: This worked, but I wanted it to just see if the player was colliding with the level sprite, not whether the player was colliding with a dark or light color.

I reprompted:
Redo it but make it so that its a collision of the player touches the level sprite. I am not going to have dark vs. light pixels. Instead, I will have a background sprite for all levels.

Finally, it gave me this, which checked if the given pixel is opaque instead of checking the brightness noting that if it's opaque it's part of the level.
```java
int alpha = (levelImage.getRGB(px, py) >> 24) & 0xFF;
if (alpha > 0) {   // opaque pixel == part of the level sprite
    return true;
}
return false;
```

At the end I verified by running Main.java and running the player into the wall which sent it back to the top left. I only verified the last diff, as I rejected the other two.

Recovery technique: I reprompted in order to specify exactly the implementation I wanted for each diff.

Next time, I would specify exactly how I wanted the collisions implemented and to not change current scripts. A better prompt would've been something along the lines of: Make a level sprite, and make it so that each level is accessible by level[number].png (up to 3 for now) and add a placeholder for those. For the level collisions, make it so that if the player touches the level sprite, it will go back to the top left. Do not change current scripts.