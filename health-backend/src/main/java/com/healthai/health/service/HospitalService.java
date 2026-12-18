package com.healthai.health.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class HospitalService {

    private static final double SEARCH_RADIUS_KM = 5.0;
    private static final int LIMIT = 50;
    private final ObjectMapper mapper;
    private final Path datasetPath;
    private Dataset cached;
    private FileTime cachedModified;
    private long cachedSize = -1;

    private record Facility(String id, String name, String type, String address,
                            String phone, double lat, double lng) {}
    private record Dataset(String sourceFile, String importedAtUtc, List<Facility> facilities) {}
    private record Nearby(Facility facility, double distanceKm) {}

    public HospitalService(ObjectMapper mapper,
            @Value("${health.hospitals.file:data/hospitals.json}") String datasetFile) {
        this.mapper = mapper;
        this.datasetPath = Path.of(datasetFile);
    }

    public Object search(String query, Double lat, Double lng) {
        Support.require(query != null && query.length() <= 200,
                "Facility name must be 200 characters or fewer");
        Support.require(lat != null && lng != null
                        && Double.isFinite(lat) && Double.isFinite(lng)
                        && Math.abs(lat) <= 90 && Math.abs(lng) <= 180,
                "Choose a location or enter valid latitude and longitude");

        double searchLat = Math.round(lat * 100.0) / 100.0;
        double searchLng = Math.round(lng * 100.0) / 100.0;
        String filter = query.strip().toLowerCase(Locale.ROOT);
        Dataset dataset = loadDataset();
        List<Nearby> matches = dataset.facilities().stream()
                .filter(f -> filter.isEmpty()
                        || f.name().toLowerCase(Locale.ROOT).contains(filter)
                        || f.type().toLowerCase(Locale.ROOT).contains(filter))
                .map(f -> new Nearby(f, distanceKm(searchLat, searchLng, f.lat(), f.lng())))
                .filter(n -> n.distanceKm() <= SEARCH_RADIUS_KM)
                .sorted(Comparator.comparingDouble(Nearby::distanceKm))
                .toList();

        return Map.of(
                "places", matches.stream().limit(LIMIT).map(this::toResponse).toList(),
                "source", "OpenStreetMap",
                "dataMode", "OFFLINE_SNAPSHOT",
                "sourceFile", dataset.sourceFile(),
                "importedAtUtc", dataset.importedAtUtc(),
                "radiusKm", SEARCH_RADIUS_KM,
                "limited", matches.size() > LIMIT);
    }

    private synchronized Dataset loadDataset() {
        if (!Files.isRegularFile(datasetPath)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Hospital dataset not installed. Run import_hospitals.py first.");
        }
        try {
            FileTime modified = Files.getLastModifiedTime(datasetPath);
            long size = Files.size(datasetPath);
            if (cached != null && size == cachedSize && modified.equals(cachedModified)) {
                return cached;
            }
            if (size > 30L * 1024 * 1024) {
                throw new IOException("Dataset exceeds supported size limit");
            }
            JsonNode data = mapper.readTree(datasetPath.toFile());
            if (data == null || !"OpenStreetMap".equals(data.path("source").asText())
                    || !data.path("facilities").isArray()) {
                throw new IOException("Invalid dataset structure");
            }
            List<Facility> facilities = new ArrayList<>();
            for (JsonNode item : data.path("facilities")) {
                String id = item.path("id").asText("");
                String name = item.path("name").asText("").strip();
                String type = item.path("type").asText("");
                if (!id.matches("(node|way|relation)/[0-9]+") || name.isBlank()
                        || !(type.equals("Hospital") || type.equals("Clinic"))
                        || !item.path("lat").isNumber() || !item.path("lng").isNumber()) continue;
                double lat = item.path("lat").asDouble(), lng = item.path("lng").asDouble();
                if (!Double.isFinite(lat) || !Double.isFinite(lng)
                        || Math.abs(lat) > 90 || Math.abs(lng) > 180) continue;
                facilities.add(new Facility(id, name, type,
                        item.path("address").asText(""), item.path("phone").asText(""), lat, lng));
            }
            if (facilities.isEmpty()) throw new IOException("Dataset has no valid facilities");
            cached = new Dataset(data.path("sourceFile").asText("Local OSM extract"),
                    data.path("importedAtUtc").asText(""), List.copyOf(facilities));
            cachedModified = modified;
            cachedSize = size;
            return cached;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Hospital dataset cannot be read. Run the importer again.");
        }
    }

    private static double distanceKm(double lat, double lng, double toLat, double toLng) {
        double a = Math.sin(Math.toRadians(toLat - lat) / 2);
        double b = Math.sin(Math.toRadians(toLng - lng) / 2);
        double h = a * a + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(toLat)) * b * b;
        return 6371 * 2 * Math.asin(Math.sqrt(Math.max(0, Math.min(1, h))));
    }

    private Map<String, Object> toResponse(Nearby nearby) {
        Facility f = nearby.facility();
        return Map.of("id", f.id(), "displayName", Map.of("text", f.name()),
                "facilityType", f.type(), "formattedAddress", f.address(),
                "nationalPhoneNumber", f.phone(),
                "location", Map.of("latitude", f.lat(), "longitude", f.lng()),
                "mapUrl", "https://www.openstreetmap.org/" + f.id(),
                "distanceKm", Math.round(nearby.distanceKm() * 10.0) / 10.0);
    }
}
