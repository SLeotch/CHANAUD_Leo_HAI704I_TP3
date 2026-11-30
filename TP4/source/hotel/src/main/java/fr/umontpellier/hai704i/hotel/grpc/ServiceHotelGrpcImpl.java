package fr.umontpellier.hai704i.hotel.grpc;

import fr.umontpellier.hai704i.contrats.hotel.v1.ServiceHotelGrpc;
import org.springframework.stereotype.Service;

/**
 * Le service gRPC de l'hotel.
 *
 * Il HERITE de la classe engendree par protoc a partir de hotel.proto.
 * Grace a @Service, Spring le trouve et l'enregistre dans le serveur gRPC.
 * Pour l'instant il est vide : chaque rpc ajoute au contrat (A2, A3)
 * deviendra ici une methode a redefinir (@Override).
 */
@Service
public class ServiceHotelGrpcImpl extends ServiceHotelGrpc.ServiceHotelImplBase {
}
