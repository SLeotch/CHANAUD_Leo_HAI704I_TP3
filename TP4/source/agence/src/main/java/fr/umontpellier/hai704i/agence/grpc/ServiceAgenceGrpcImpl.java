package fr.umontpellier.hai704i.agence.grpc;

import fr.umontpellier.hai704i.contrats.agence.v1.ServiceAgenceGrpc;
import org.springframework.stereotype.Service;

/**
 * Le service gRPC de l'agence, appele par le comparateur.
 *
 * Il HERITE de la classe engendree par protoc a partir de agence.proto.
 * Grace a @Service, Spring l'enregistre dans le serveur gRPC de l'agence.
 * Pour l'instant il est vide : les methodes viendront a l'etape A5.
 */
@Service
public class ServiceAgenceGrpcImpl extends ServiceAgenceGrpc.ServiceAgenceImplBase {
}
