using Grpc.Core;
using ShiftMatch.Matching.Grpc;
using ShiftMatch.Matching.Rules;

namespace ShiftMatch.Matching.Services;

// Implements the contract in matching.proto. The server has no database and receives all data in the call.
public class MatchingServiceImpl : MatchingService.MatchingServiceBase
{
    private readonly MatchingAssessor assessor;
    private readonly ILogger<MatchingServiceImpl> log;

    public MatchingServiceImpl(MatchingAssessor assessor, ILogger<MatchingServiceImpl> log)
    {
        this.assessor = assessor;
        this.log = log;
    }

    public override Task<AssessmentResponse> AssessApplicants(ApplicantsRequest request, ServerCallContext context)
    {
        log.LogInformation("AssessApplicants: shift {ShiftId} with {Count} applicants", request.Shift.Id, request.Substitutes.Count);
        var response = new AssessmentResponse();
        response.Assessments.AddRange(request.Substitutes.Select(substitute => assessor.Assess(request.Shift, substitute)));
        return Task.FromResult(response);
    }

    public override Task<AssessmentResponse> AssessShifts(ShiftsRequest request, ServerCallContext context)
    {
        log.LogInformation("AssessShifts: substitute {SubstituteId} and {Count} shifts", request.Substitute.Id, request.Shifts.Count);
        var response = new AssessmentResponse();
        response.Assessments.AddRange(request.Shifts.Select(shift => assessor.Assess(shift, request.Substitute)));
        return Task.FromResult(response);
    }
}
