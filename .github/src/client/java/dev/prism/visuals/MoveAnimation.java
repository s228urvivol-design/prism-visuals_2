package dev.prism.visuals;

/** Start point and start time of a slot-arrival animation (kept outside the mixin class on purpose). */
record MoveAnimation(float fromX, float fromY, long startedAt) {
}
