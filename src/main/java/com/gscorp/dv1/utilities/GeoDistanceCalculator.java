package com.gscorp.dv1.utilities;

public class GeoDistanceCalculator {

    private GeoDistanceCalculator() {}

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadius = 6_371_000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * earthRadius * Math.asin(Math.sqrt(a));
    }

}
