import type { PersonCard, Project, ProjectMember } from "./api";

/**
 * Projects from before names were stored only know people's IDs. The people directory fills the
 * gap until that person next acts and the project service records their name itself.
 */
export function namedProject(project: Project, people: PersonCard[]): Project {
  if (project.ownerName) return project;
  const owner = people.find((p) => p.id === project.ownerId);
  return owner ? { ...project, ownerName: owner.fullName, ownerRole: project.ownerRole || owner.role } : project;
}

export function namedMembers(members: ProjectMember[], people: PersonCard[]): ProjectMember[] {
  return members.map((member) => {
    if (member.name) return member;
    const person = people.find((p) => p.id === member.userId);
    return person ? { ...member, name: person.fullName, userRole: member.userRole || person.role } : member;
  });
}
