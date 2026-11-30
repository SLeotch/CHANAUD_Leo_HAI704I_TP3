/**
 * Couche gRPC de l'hotel : la "porte d'entree" reseau.
 * Ici, une classe herite de ServiceHotelGrpc.ServiceHotelImplBase (engendree)
 * et traduit : message gRPC -> objet du domaine -> appel au service -> reponse ou statut.
 * Aucune regle metier ici.
 */
package fr.umontpellier.hai704i.hotel.grpc;
