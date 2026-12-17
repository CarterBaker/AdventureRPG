#version 330 core

/*
 * The debug UV pass shows its quad's UV as red and green.
 */

in vec2 v_uv;
out vec4 fragColor;

void main() {
    fragColor = vec4(v_uv, 0.0, 1.0);
}
