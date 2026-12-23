package net.blackmarket.companion.life;

import java.util.regex.Pattern;

/** 3.7k, the owner: "Emma calls her mom "Queen Ava" instead of Mom. She shouldn't do that. She should also call Pearl, Aunt Pearl." Whatever a line was put together from ({other}, a talk, the pack's own words), it comes
 *  out as she'd say it */
final class Kin {
	private Kin() {}
	private static final Pattern MOM = Pattern.compile("\\b(?:Queen )?Ava\\b|\\bMother\\b|\\bMum\\b"), AUNT = Pattern.compile("\\b(?:Queen |Aunt )?Pearl\\b");

	static String fix(String key, String s) {
		if (s == null || !"emma".equals(key)) return s;
		return AUNT.matcher(MOM.matcher(s).replaceAll("Mom")).replaceAll("Aunt Pearl");
	}
}
