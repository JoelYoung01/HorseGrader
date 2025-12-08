# Grade Badge Texture Specification

## File: `grade_badges.png`

### Dimensions
- **Total Width**: 384 pixels (6 grades × 64 pixels each)
- **Total Height**: 16 pixels
- **Format**: PNG with transparency support

### Layout
The texture contains 6 grade badges arranged horizontally from left to right, each containing the full text:

1. **S Tier** (Purple) - Position: x=0-63, y=0-15
   - Text: "S Tier" (full text, not just "S")
   - Color: Purple (#9D4EDD or similar fantasy purple)
   - Style: Awesome, epic, glowing effects
   - Should look impressive and powerful

2. **A Tier** (Gold) - Position: x=64-127, y=0-15
   - Text: "A Tier"
   - Color: Gold (#FFD700 or similar)
   - Style: Elegant and refined

3. **B Tier** (Silver) - Position: x=128-191, y=0-15
   - Text: "B Tier"
   - Color: Silver (#C0C0C0 or similar)
   - Style: Clean and professional

4. **C Tier** (Copper) - Position: x=192-255, y=0-15
   - Text: "C Tier"
   - Color: Copper (#B87333 or similar)
   - Style: Simple and functional

5. **D Tier** (Gray) - Position: x=256-319, y=0-15
   - Text: "D Tier"
   - Color: Gray (#808080 or similar)
   - Style: Plain and basic

6. **F Tier** (Red) - Position: x=320-383, y=0-15
   - Text: "F Tier"
   - Color: Red (#FF0000 or similar)
   - Style: Not cool, basic, unimpressive

### Design Guidelines
- Fantasy pixel art style
- Each badge must contain the full text: "S Tier", "A Tier", "B Tier", "C Tier", "D Tier", "F Tier"
- Higher tiers should have more visual effects (glows, sparkles, etc.)
- Lower tiers should be more plain
- Use transparency for backgrounds
- Ensure good contrast for readability
- Text should be clearly visible and styled according to tier quality

### Usage in Code
The texture is loaded at: `horse-grader:textures/gui/grade_badges.png`
Each grade badge is 64×16 pixels and positioned based on the grade letter.

