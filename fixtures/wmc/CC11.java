package wmc;

public class CC11 {
	public boolean matches(String value) {
		if ("a||b".equals(value) || value.contains("&") || value.indexOf('|') >= 0) {
			return true;
		}
		return false;
	}

	public boolean hasFlags(int mask) {
		if ((mask & 1) != 0 && (mask | 4) == mask) {
			return true;
		}
		return false;
	}
}
