package dk.via.shiftmatch.matching;

import com.google.protobuf.Timestamp;
import dk.via.shiftmatch.entiteter.Kompetence;
import dk.via.shiftmatch.entiteter.Tidsrum;
import dk.via.shiftmatch.entiteter.Vagt;
import dk.via.shiftmatch.entiteter.Vikar;
import dk.via.shiftmatch.fejl.MatchingUtilgaengeligException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import shiftmatch.matching.grpc.AnsoegerAnmodning;
import shiftmatch.matching.grpc.MatchingServiceGrpc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

// Kalder matchingserveren med koden, der er genereret ud fra matching.proto
@Component
public class GrpcMatchingKlient implements MatchingKlient {
    private static final Logger log = LoggerFactory.getLogger(GrpcMatchingKlient.class);
    private final ManagedChannel kanal;
    private final MatchingServiceGrpc.MatchingServiceBlockingStub stub;

    public GrpcMatchingKlient(@Value("${shiftmatch.matching.host}") String host,
                              @Value("${shiftmatch.matching.port}") int port) {
        kanal = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        stub = MatchingServiceGrpc.newBlockingStub(kanal);
    }

    @Override
    public List<Vurdering> vurderAnsoegere(Vagt vagt, List<Vikar> vikarer) {
        AnsoegerAnmodning anmodning = AnsoegerAnmodning.newBuilder()
                .setVagt(tilProto(vagt))
                .addAllVikarer(vikarer.stream().map(GrpcMatchingKlient::tilProto).toList())
                .build();
        log.info("Kalder matchingserveren: VurderAnsoegere for vagt {} med {} ansøgere", vagt.getId(), vikarer.size());
        try {
            List<Vurdering> vurderinger = stub.withDeadlineAfter(3, TimeUnit.SECONDS).vurderAnsoegere(anmodning)
                    .getVurderingerList().stream().map(GrpcMatchingKlient::fraProto).toList();
            log.info("Svar fra matchingserveren: {} af {} er relevante",
                    vurderinger.stream().filter(Vurdering::relevant).count(), vurderinger.size());
            return vurderinger;
        } catch (StatusRuntimeException e) {
            log.warn("Matchingserveren svarer ikke: {}", e.getStatus().getCode());
            throw new MatchingUtilgaengeligException(e);
        }
    }

    @PreDestroy
    void luk() {
        kanal.shutdown();
    }

    private static shiftmatch.matching.grpc.Vagt tilProto(Vagt vagt) {
        return shiftmatch.matching.grpc.Vagt.newBuilder()
                .setId(vagt.getId())
                .setTidsrum(tilProto(vagt.getTidsrum()))
                .addAllKompetencekrav(vagt.getKompetencekrav().stream().map(k -> Kompetence.normaliser(k.getNavn())).toList())
                .build();
    }

    private static shiftmatch.matching.grpc.Vikar tilProto(Vikar vikar) {
        return shiftmatch.matching.grpc.Vikar.newBuilder()
                .setId(vikar.getId())
                .addAllKompetencer(vikar.getKompetencer().stream().map(k -> Kompetence.normaliser(k.getNavn())).toList())
                .addAllTilgaengelighed(vikar.getTilgaengelighed().stream().map(t -> tilProto(t.getTidsrum())).toList())
                .build();
    }

    private static shiftmatch.matching.grpc.Tidsrum tilProto(Tidsrum tidsrum) {
        return shiftmatch.matching.grpc.Tidsrum.newBuilder()
                .setStart(tilProto(tidsrum.getStart()))
                .setSlut(tilProto(tidsrum.getSlut()))
                .build();
    }

    private static Timestamp tilProto(OffsetDateTime tid) {
        return Timestamp.newBuilder().setSeconds(tid.toEpochSecond()).setNanos(tid.getNano()).build();
    }

    private static Vurdering fraProto(shiftmatch.matching.grpc.Vurdering v) {
        return new Vurdering(v.getVagtId(), v.getVikarId(),
                v.getKravList().stream().map(k -> new Vurdering.KravResultat(k.getKompetence(), k.getOpfyldt())).toList(),
                v.getTilgaengeligIHeleVagten(), v.getRelevant());
    }
}
