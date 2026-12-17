/*
 * The depth a full-screen pass draws its quad at: just inside the far plane, so the pass lies behind everything the
 * scene drew and is only shown where the depth test finds nothing nearer.
 */

const float SCREEN_PASS_DEPTH = 0.9999;
