package com.acceleratedinsight.supplierclassification.util;

import java.util.Arrays;

public class FuzzyUtil {

	public static double tokenSortRatio(String s1, String s2) {
		if (s1 == null)
			s1 = "";
		if (s2 == null)
			s2 = "";

		s1 = s1.trim().toLowerCase();
		s2 = s2.trim().toLowerCase();

		if (s1.isEmpty() || s2.isEmpty()) {
			return 0.0;
		}

		String t1 = sortTokens(s1);
		String t2 = sortTokens(s2);

		return sequenceMatcherRatio(t1, t2) * 100.0;
	}

	private static String sortTokens(String s) {
		String[] tokens = s.split("\\s+");
		Arrays.sort(tokens);
		return String.join(" ", tokens);
	}

	private static double sequenceMatcherRatio(String a, String b) {
		int matches = longestCommonSubsequence(a, b);
		return (2.0 * matches) / (a.length() + b.length());
	}

	private static int longestCommonSubsequence(String a, String b) {
		int m = a.length(), n = b.length();
		int[][] dp = new int[m + 1][n + 1];
		for (int i = 1; i <= m; i++) {
			for (int j = 1; j <= n; j++) {
				if (a.charAt(i - 1) == b.charAt(j - 1)) {
					dp[i][j] = dp[i - 1][j - 1] + 1;
				} else {
					dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
				}
			}
		}
		return dp[m][n];
	}
}
