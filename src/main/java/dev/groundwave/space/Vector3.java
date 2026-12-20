package dev.groundwave.space;

/** Minecraft-free double vector used by virtual stations and propagation paths. */
public record Vector3(double x, double y, double z) {
	public Vector3 add(Vector3 other) {
		return new Vector3(x + other.x, y + other.y, z + other.z);
	}

	public Vector3 add(double dx, double dy, double dz) {
		return new Vector3(x + dx, y + dy, z + dz);
	}

	public Vector3 subtract(Vector3 other) {
		return new Vector3(x - other.x, y - other.y, z - other.z);
	}

	public Vector3 scale(double factor) {
		return new Vector3(x * factor, y * factor, z * factor);
	}

	public Vector3 lerp(Vector3 other, double t) {
		return new Vector3(x + (other.x - x) * t, y + (other.y - y) * t, z + (other.z - z) * t);
	}

	public double length() {
		return Math.sqrt(x * x + y * y + z * z);
	}

	public double distanceTo(Vector3 other) {
		return subtract(other).length();
	}

	public double dot(Vector3 other) {
		return x * other.x + y * other.y + z * other.z;
	}

	public Vector3 normalize() {
		double length = length();
		return length > 1.0e-12 ? scale(1.0 / length) : new Vector3(0, 0, 0);
	}
}
