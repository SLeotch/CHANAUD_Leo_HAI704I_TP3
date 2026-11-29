package fr.umontpellier.hai704i.hotel.depot.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data écrit tout seul le SQL (findAll, findById, save...). */
interface OffreJpaRepository extends JpaRepository<OffreEntite, Long> { }
