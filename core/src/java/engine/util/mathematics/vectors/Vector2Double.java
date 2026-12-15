package engine.util.mathematics.vectors;

import engine.root.EngineUtility;
import engine.util.mathematics.extras.Direction2Vector;

public class Vector2Double extends EngineUtility {

    /*
     * Mutable two-component double vector with in-place arithmetic.
     */

    // Data
    public double x, y;

    // Constructor \\

    public Vector2Double(double x, double y) {

        this.x = x;
        this.y = y;
    }

    public Vector2Double() {
        this(0, 0);
    }

    public Vector2Double(double scalar) {
        this(scalar, scalar);
    }

    public Vector2Double(Vector2Double other) {
        this(other.x, other.y);
    }

    // Set \\

    public Vector2Double set(double x, double y) {

        this.x = x;
        this.y = y;

        return this;
    }

    public Vector2Double set(double scalar) {
        return set(scalar, scalar);
    }

    public Vector2Double set(Vector2Double other) {
        return set(other.x, other.y);
    }

    // Addition \\

    public Vector2Double add(double x, double y) {

        this.x += x;
        this.y += y;

        return this;
    }

    public Vector2Double add(double scalar) {
        return add(scalar, scalar);
    }

    public Vector2Double add(Vector2Double other) {
        return add(other.x, other.y);
    }

    // Subtraction \\

    public Vector2Double subtract(double x, double y) {

        this.x -= x;
        this.y -= y;

        return this;
    }

    public Vector2Double subtract(double scalar) {
        return subtract(scalar, scalar);
    }

    public Vector2Double subtract(Vector2Double other) {
        return subtract(other.x, other.y);
    }

    // Multiplication \\

    public Vector2Double multiply(double x, double y) {

        this.x *= x;
        this.y *= y;

        return this;
    }

    public Vector2Double multiply(double scalar) {
        return multiply(scalar, scalar);
    }

    public Vector2Double multiply(Vector2Double other) {
        return multiply(other.x, other.y);
    }

    // Division \\

    public Vector2Double divide(double x, double y) {

        if (x == 0 || y == 0)
            throwException("Division by zero");

        this.x /= x;
        this.y /= y;

        return this;
    }

    public Vector2Double divide(double scalar) {
        return divide(scalar, scalar);
    }

    public Vector2Double divide(Vector2Double other) {
        return divide(other.x, other.y);
    }

    // Normalization \\

    public double length() {
        return Math.sqrt(x * x + y * y);
    }

    public double lengthSquared() {
        return x * x + y * y;
    }

    public Vector2Double normalize() {

        double len = length();

        if (len == 0)
            return this;

        this.x /= len;
        this.y /= len;

        return this;
    }

    // Direction Mapping \\

    public Vector2Double up() {

        this.x = Direction2Vector.NORTH.x;
        this.y = Direction2Vector.NORTH.y;

        return this;
    }

    public Vector2Double down() {

        this.x = Direction2Vector.SOUTH.x;
        this.y = Direction2Vector.SOUTH.y;

        return this;
    }

    public Vector2Double left() {

        this.x = Direction2Vector.WEST.x;
        this.y = Direction2Vector.WEST.y;

        return this;
    }

    public Vector2Double right() {

        this.x = Direction2Vector.EAST.x;
        this.y = Direction2Vector.EAST.y;

        return this;
    }

    // Java \\

    @Override
    public boolean equals(Object obj) {

        if (obj instanceof Vector2Double v)
            return this.x == v.x && this.y == v.y;

        return false;
    }

    @Override
    public int hashCode() {
        return 31 * Double.hashCode(x) + Double.hashCode(y);
    }

    @Override
    public String toString() {
        return "Vector2Double(" + x + ", " + y + ")";
    }

    // Utility \\

    public boolean hasValues() {
        return x != 0 || y != 0;
    }
}