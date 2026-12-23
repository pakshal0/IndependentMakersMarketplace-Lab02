package edu.sst.independentmakersmarketplace.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Tag rules shared by both services
final class Tags {

    private Tags() {
    }

    // Trim and lower-case, so "Ceramics" and " ceramics " become one tag
    static Set<String> normalize(Collection<String> tags) {
        Set<String> result = new HashSet<>();
        for (String tag : tags) {
            result.add(tag.trim().toLowerCase(Locale.ROOT));
        }
        return result;
    }

    static String requireSearchTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.trim();
    }

    static List<String> sorted(Set<String> tags) {
        return tags.stream().sorted().toList();
    }
}
