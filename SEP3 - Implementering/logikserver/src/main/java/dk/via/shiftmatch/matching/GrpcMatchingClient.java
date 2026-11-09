package dk.via.shiftmatch.matching;

import com.google.protobuf.Timestamp;
import dk.via.shiftmatch.entities.Competence;
import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.entities.TimeRange;
import dk.via.shiftmatch.exceptions.MatchingUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import shiftmatch.matching.grpc.ApplicantsRequest;
import shiftmatch.matching.grpc.AssessmentResponse;
import shiftmatch.matching.grpc.MatchingServiceGrpc;
import shiftmatch.matching.grpc.ShiftsRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

// Calls the matching server with the code generated from matching.proto.
// The generated classes have the same names as the entities, so they are written with their full package name.
@Component
public class GrpcMatchingClient implements MatchingClient {
    private static final Logger log = LoggerFactory.getLogger(GrpcMatchingClient.class);
    private final ManagedChannel channel;
    private final MatchingServiceGrpc.MatchingServiceBlockingStub stub;

    @Autowired
    public GrpcMatchingClient(@Value("${shiftmatch.matching.host}") String host,
                              @Value("${shiftmatch.matching.port}") int port) {
        this(ManagedChannelBuilder.forAddress(host, port).usePlaintext().build());
    }

    // Used by the integration test, which connects to an in-process gRPC server
    public GrpcMatchingClient(ManagedChannel channel) {
        this.channel = channel;
        this.stub = MatchingServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public List<Assessment> assessApplicants(Shift shift, List<Substitute> substitutes) {
        ApplicantsRequest request = ApplicantsRequest.newBuilder()
                .setShift(toProto(shift))
                .addAllSubstitutes(substitutes.stream().map(GrpcMatchingClient::toProto).toList())
                .build();
        log.info("Calling the matching server: AssessApplicants for shift {} with {} applicants", shift.getId(), substitutes.size());
        return call(() -> stub.withDeadlineAfter(3, TimeUnit.SECONDS).assessApplicants(request));
    }

    @Override
    public List<Assessment> assessShifts(Substitute substitute, List<Shift> shifts) {
        ShiftsRequest request = ShiftsRequest.newBuilder()
                .setSubstitute(toProto(substitute))
                .addAllShifts(shifts.stream().map(GrpcMatchingClient::toProto).toList())
                .build();
        log.info("Calling the matching server: AssessShifts for substitute {} with {} shifts", substitute.getId(), shifts.size());
        return call(() -> stub.withDeadlineAfter(3, TimeUnit.SECONDS).assessShifts(request));
    }

    private List<Assessment> call(Supplier<AssessmentResponse> rpc) {
        try {
            List<Assessment> assessments = rpc.get().getAssessmentsList().stream().map(GrpcMatchingClient::fromProto).toList();
            log.info("Response from the matching server: {} of {} are relevant",
                    assessments.stream().filter(Assessment::relevant).count(), assessments.size());
            return assessments;
        } catch (StatusRuntimeException e) {
            log.warn("The matching server does not respond: {}", e.getStatus().getCode());
            throw new MatchingUnavailableException(e);
        }
    }

    @PreDestroy
    void close() {
        channel.shutdown();
    }

    private static shiftmatch.matching.grpc.Shift toProto(Shift shift) {
        return shiftmatch.matching.grpc.Shift.newBuilder()
                .setId(shift.getId())
                .setTimeRange(toProto(shift.getTimeRange()))
                .addAllRequiredCompetences(shift.getRequiredCompetences().stream().map(c -> Competence.normalize(c.getName())).toList())
                .build();
    }

    private static shiftmatch.matching.grpc.Substitute toProto(Substitute substitute) {
        return shiftmatch.matching.grpc.Substitute.newBuilder()
                .setId(substitute.getId())
                .addAllCompetences(substitute.getCompetences().stream().map(c -> Competence.normalize(c.getName())).toList())
                .addAllAvailability(substitute.getAvailability().stream().map(a -> toProto(a.getTimeRange())).toList())
                .build();
    }

    private static shiftmatch.matching.grpc.TimeRange toProto(TimeRange timeRange) {
        return shiftmatch.matching.grpc.TimeRange.newBuilder()
                .setStart(toProto(timeRange.getStart()))
                .setEnd(toProto(timeRange.getEnd()))
                .build();
    }

    private static Timestamp toProto(OffsetDateTime time) {
        return Timestamp.newBuilder().setSeconds(time.toEpochSecond()).setNanos(time.getNano()).build();
    }

    private static Assessment fromProto(shiftmatch.matching.grpc.Assessment a) {
        return new Assessment(a.getShiftId(), a.getSubstituteId(),
                a.getRequirementsList().stream().map(r -> new Assessment.RequirementResult(r.getCompetence(), r.getMet())).toList(),
                a.getAvailableForWholeShift(), a.getRelevant());
    }
}
