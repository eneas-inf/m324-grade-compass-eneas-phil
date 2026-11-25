package ch.bbzw.m324.grade_compass.subject;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Business logic for subjects (school subjects such as Mathematics).
 * Names are unique, ignoring case, and are stored without leading or trailing whitespace.
 */
@Service
public class SubjectService {

    private final SubjectRepository repository;

    /**
     * Creates the service.
     *
     * @param repository repository used to store and read subjects
     */
    public SubjectService(SubjectRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a new subject. The name is trimmed before it is saved.
     *
     * @param request request containing the name of the new subject
     * @return the saved subject
     * @throws ResponseStatusException with status 409 (Conflict) if a subject with the same name already exists
     */
    public SubjectResponse create(CreateSubjectRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        return SubjectResponse.from(repository.save(new Subject(name)));
    }

    /**
     * Returns all subjects.
     *
     * @return all stored subjects, empty if there are none
     */
    public List<SubjectResponse> findAll() {
        return repository.findAll().stream().map(SubjectResponse::from).toList();
    }

    /**
     * Renames an existing subject. The new name is trimmed before it is saved.
     *
     * @param id id of the subject to rename
     * @param request request containing the new name
     * @return the updated subject
     * @throws ResponseStatusException with status 404 (Not Found) if no subject with this id exists
     * @throws ResponseStatusException with status 409 (Conflict) if another subject already has this name
     */
    @Transactional
    public SubjectResponse update(Long id, CreateSubjectRequest request) {
        Subject subject = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id));
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject already exists: " + name);
        }
        subject.setName(name);
        return SubjectResponse.from(repository.save(subject));
    }

    /**
     * Deletes a subject.
     *
     * @param id id of the subject to delete
     * @throws ResponseStatusException with status 404 (Not Found) if no subject with this id exists
     */
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found: " + id);
        }
        repository.deleteById(id);
    }
}
