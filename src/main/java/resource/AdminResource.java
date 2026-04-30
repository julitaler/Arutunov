package resource;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import service.AdmissionService;

@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
public class AdminResource {
    private final AdmissionService service = new AdmissionService();

    @POST
    @Path("/finalize/{facultyId}")
    public Response finalize(@PathParam("facultyId") long facultyId) {
        try {
            String result = service.finalizeAdmission(facultyId);
            return Response.ok().entity("{\"message\":\"" + result + "\"}").build();
        } catch (Exception e) {
            return Response.status(400).entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }
}