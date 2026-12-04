package it.itsincom.service.model;

import java.math.BigInteger;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ByteRange(long start, long end) {
    private static final Pattern RANGE_PATTERN = Pattern.compile("(?i)^bytes=(\\d*)-(\\d*)$");

    public static Optional<ByteRange> parse(String rangeHeader, long totalSize) {
        if (rangeHeader == null || totalSize <= 0) {
            return Optional.empty();
        }

        Matcher matcher = RANGE_PATTERN.matcher(rangeHeader.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }

        String startValue = matcher.group(1);
        String endValue = matcher.group(2);
        if (startValue.isEmpty() && endValue.isEmpty()) {
            return Optional.empty();
        }

        BigInteger totalSizeValue = BigInteger.valueOf(totalSize);
        if (startValue.isEmpty()) {
            BigInteger suffixLength = new BigInteger(endValue);
            if (suffixLength.signum() <= 0) {
                return Optional.empty();
            }

            long start = totalSizeValue.subtract(suffixLength).max(BigInteger.ZERO).longValueExact();
            return Optional.of(new ByteRange(start, totalSize - 1));
        }

        BigInteger startValueParsed = new BigInteger(startValue);
        if (startValueParsed.compareTo(totalSizeValue) >= 0) {
            return Optional.empty();
        }

        BigInteger endValueParsed = endValue.isEmpty()
                ? totalSizeValue.subtract(BigInteger.ONE)
                : new BigInteger(endValue);
        if (endValueParsed.compareTo(startValueParsed) < 0) {
            return Optional.empty();
        }

        long start = startValueParsed.longValueExact();
        long end = endValueParsed.min(totalSizeValue.subtract(BigInteger.ONE)).longValueExact();
        return Optional.of(new ByteRange(start, end));
    }

    public long length() {
        return end - start + 1;
    }
}
