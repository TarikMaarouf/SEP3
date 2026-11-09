package dk.via.shiftmatch.integration;

import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.GrpcMatchingClient;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import shiftmatch.matching.grpc.ApplicantsRequest;
import shiftmatch.matching.grpc.AssessmentResponse;
import shiftmatch.matching.grpc.MatchingServiceGrpc;
import shiftmatch.matching.grpc.RequirementResult;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static dk.via.shiftmatch.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Integration test of the gRPC contract on the Java side: GrpcMatchingClient talks to a gRPC server built from
// the same matching.proto. It checks that the entities are converted correctly to and from the contract.
class GrpcMatchingClientIntegrationTest {
    private Server server;
    private ManagedChannel channel;

    @AfterEach
    void stop() {
        if (channel != null) channel.shutdownNow();
        if (server != null) server.shutdownNow();
    }

    @Test
    @DisplayName("assessApplicants sends the shift, the substitutes' normalized competences and availability, and reads the response")
    void assessApplicants() throws Exception {
        AtomicReference<ApplicantsRequest> received = new AtomicReference<>();
        start(new MatchingServiceGrpc.MatchingServiceImplBase() {
            @Override
            public void assessApplicants(ApplicantsRequest request, StreamObserver<AssessmentResponse> response) {
                received.set(request);
                response.onNext(AssessmentResponse.newBuilder().addAssessments(shiftmatch.matching.grpc.Assessment.newBuilder()
                        .setShiftId(10).setSubstituteId(2)
                        .addRequirements(RequirementResult.newBuilder().setCompetence("dansk").setMet(true))
                        .setAvailableForWholeShift(true).setRelevant(true)).build());
                response.onCompleted();
            }
        });
        Substitute anna = substitute(2, "Anna");
        anna.addCompetence(new Competence(" Dansk "));
        anna.addAvailability(new TimeRange(day(2, 7), day(2, 17)));
        Shift shift = shift(10, employer(1), 2, 8, 12, competence(1, "dansk"));

        List<Assessment> result = new GrpcMatchingClient(channel).assessApplicants(shift, List.of(anna));

        ApplicantsRequest request = received.get();
        assertThat(request.getShift().getId()).isEqualTo(10);
        assertThat(request.getShift().getRequiredCompetencesList()).containsExactly("dansk");
        assertThat(request.getShift().getTimeRange().getStart().getSeconds()).isEqualTo(day(2, 8).toEpochSecond());
        assertThat(request.getSubstitutes(0).getCompetencesList()).containsExactly("dansk");
        assertThat(request.getSubstitutes(0).getAvailabilityCount()).isEqualTo(1);
        assertThat(result).containsExactly(new Assessment(10, 2, List.of(new Assessment.RequirementResult("dansk", true)), true, true));
    }

    @Test
    @DisplayName("Design document 1.6: if the matching server does not respond, MATCHING_UNAVAILABLE is returned")
    void matchingUnavailable() throws Exception {
        start(new MatchingServiceGrpc.MatchingServiceImplBase() {
        });
        server.shutdownNow().awaitTermination();
        GrpcMatchingClient client = new GrpcMatchingClient(channel);
        assertThatThrownBy(() -> client.assessShifts(substitute(2, "Anna"), List.of(shift(10, employer(1), 2, 8, 12))))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo(ErrorCode.MATCHING_UNAVAILABLE);
    }

    private void start(MatchingServiceGrpc.MatchingServiceImplBase service) throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor().addService(service).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
    }
}
