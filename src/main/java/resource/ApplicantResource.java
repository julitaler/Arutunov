package resource;

import entity.Applicant;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import service.AdmissionService;
import java.util.List;

@Path("/applicants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ApplicantResource {
    private final AdmissionService service = new AdmissionService();

    @POST
    public Response register(ApplicantDTO dto) {
        System.out.println("=== Registering applicant ===");
        System.out.println("Name: " + dto.fullName);
        System.out.println("Certificate: " + dto.certificateScore);
        System.out.println("Faculty ID: " + dto.facultyId);

        try {
            Applicant a = service.registerApplicant(dto.fullName, dto.certificateScore, dto.facultyId);
            System.out.println("Created applicant with ID: " + a.getId());
            return Response.status(201).entity(a).build();
        } catch (Exception e) {
            System.err.println("Error registering: " + e.getMessage());
            e.printStackTrace();
            return Response.status(400)
                    .entity("{\"error\":\"" + e.getMessage() + "\"}")
                    .build();
        }
    }

    @POST
    @Path("/{id}/scores")
    public Response addScore(@PathParam("id") long id, ScoreDTO dto) {
        try {
            service.addExamScore(id, dto.subject, dto.score);
            return Response.ok().build();
        } catch (Exception e) {
            return Response.status(400)
                    .entity("{\"error\":\"" + e.getMessage() + "\"}")
                    .build();
        }
    }

    @GET
    @Path("/all")
    public List<Applicant> getAll() {
        return service.getAllApplicants();
    }

    public static class ApplicantDTO {
        public String fullName;
        public int certificateScore;
        public long facultyId;
    }

    public static class ScoreDTO {
        public String subject;
        public int score;
    }
}