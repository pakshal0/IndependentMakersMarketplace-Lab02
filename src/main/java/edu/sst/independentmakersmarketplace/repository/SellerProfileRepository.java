package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

    Optional<SellerProfile> findByEmailIgnoreCase(String email);

    @Query("select distinct p from SellerProfile p join p.tags t where lower(t) = lower(:tag) order by p.id")
    List<SellerProfile> findDistinctByTag(@Param("tag") String tag);
}
