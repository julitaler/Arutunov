package resource;

import entity.Faculty;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import service.AdmissionService;
import java.util.List;

@Path("/faculties")
@Produces(MediaType.APPLICATION_JSON)
public class FacultyResource {
    private final AdmissionService service = new AdmissionService();

    @GET
    public List<Faculty> getAll() {
        return service.getAllFaculties();
    }

    @POST
    public Response create(
            @QueryParam("name") String name,
            @QueryParam("plan") int plan,
            @QueryParam("passingScore") int passingScore) {

        try {
            if (name == null || name.trim().isEmpty()) {
                return Response.status(400).entity("{\"error\":\"Название обязательно\"}").build();
            }
            if (plan < 1) {
                return Response.status(400).entity("{\"error\":\"План должен быть > 0\"}").build();
            }
            if (passingScore < 0) {
                return Response.status(400).entity("{\"error\":\"Проходной балл не может быть отрицательным\"}").build();
            }

            Faculty f = service.createFaculty(name.trim(), plan, passingScore);
            return Response.status(201).entity(f).build();
        } catch (Exception e) {
            return Response.status(500).entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }
}