package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetJobRepository;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PCServiceDeleteGroupTest {

  @Test
  void deleteGroupDeletesAllPcsAndDependencies() {
    PCGroup group = new PCGroup(7L, "group1", new ArrayList<>());
    PC pc1 = new PC(1L, "pc1", "192.168.0.10", "AA:BB:CC:DD:EE:01", "Debian", true,
        new Date(), false, group);
    PC pc2 = new PC(2L, "pc2", "192.168.0.11", "AA:BB:CC:DD:EE:02", "Debian", true,
        new Date(), false, group);
    group.setPcs(List.of(pc1, pc2));

    Set<Long> deletedPcIds = new LinkedHashSet<>();
    Set<Long> deletedProgramPcIds = new LinkedHashSet<>();
    Set<Long> deletedRegistrationPcIds = new LinkedHashSet<>();
    Set<Long> deletedTargetPcIds = new LinkedHashSet<>();
    List<Long> deletedGroupIds = new ArrayList<>();

    Map<Long, PC> pcsById = Map.of(pc1.getId(), pc1, pc2.getId(), pc2);

    PCRepository pcRepository = (PCRepository) Proxy.newProxyInstance(
        PCRepository.class.getClassLoader(),
        new Class<?>[]{PCRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          return switch (method.getName()) {
            case "findById" -> Optional.ofNullable(pcsById.get((Long) args[0]));
            case "findByPcGroup_IdOrderByName" -> List.of(pc1, pc2);
            case "deleteById" -> {
              deletedPcIds.add((Long) args[0]);
              yield null;
            }
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });

    PCRegistrationRepository pcRegistrationRepository =
        (PCRegistrationRepository) Proxy.newProxyInstance(
            PCRegistrationRepository.class.getClassLoader(),
            new Class<?>[]{PCRegistrationRepository.class},
            (proxy, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                  case "toString" -> "pcRegistrationRepositoryStub";
                  case "hashCode" -> System.identityHashCode(proxy);
                  case "equals" -> proxy == args[0];
                  default -> null;
                };
              }
              if ("deleteByPcId".equals(method.getName())) {
                deletedRegistrationPcIds.add((Long) args[0]);
                return null;
              }
              throw new UnsupportedOperationException(method.getName());
            });

    PCGroupRepository pcGroupRepository = (PCGroupRepository) Proxy.newProxyInstance(
        PCGroupRepository.class.getClassLoader(),
        new Class<?>[]{PCGroupRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "pcGroupRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          return switch (method.getName()) {
            case "findById" -> Optional.of(group);
            case "delete" -> {
              deletedGroupIds.add(((PCGroup) args[0]).getId());
              yield null;
            }
            default -> throw new UnsupportedOperationException(method.getName());
          };
        });

    ProgramRepository programRepository = (ProgramRepository) Proxy.newProxyInstance(
        ProgramRepository.class.getClassLoader(),
        new Class<?>[]{ProgramRepository.class},
        (proxy, method, args) -> {
          if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
              case "toString" -> "programRepositoryStub";
              case "hashCode" -> System.identityHashCode(proxy);
              case "equals" -> proxy == args[0];
              default -> null;
            };
          }
          if ("deleteByPcId".equals(method.getName())) {
            deletedProgramPcIds.add((Long) args[0]);
            return null;
          }
          throw new UnsupportedOperationException(method.getName());
        });

    SoftwareInstallTargetJobRepository softwareInstallTargetJobRepository =
        (SoftwareInstallTargetJobRepository) Proxy.newProxyInstance(
            SoftwareInstallTargetJobRepository.class.getClassLoader(),
            new Class<?>[]{SoftwareInstallTargetJobRepository.class},
            (proxy, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                  case "toString" -> "softwareInstallTargetJobRepositoryStub";
                  case "hashCode" -> System.identityHashCode(proxy);
                  case "equals" -> proxy == args[0];
                  default -> null;
                };
              }
              if ("deleteByPcId".equals(method.getName())) {
                deletedTargetPcIds.add((Long) args[0]);
                return null;
              }
              throw new UnsupportedOperationException(method.getName());
            });

    PCService service = new PCService(
        pcRepository,
        pcRegistrationRepository,
        pcGroupRepository,
        programRepository,
        softwareInstallTargetJobRepository,
        null,
        null,
        null);

    service.deleteGroup(group.getId());

    assertThat(deletedPcIds).containsExactly(1L, 2L);
    assertThat(deletedProgramPcIds).containsExactly(1L, 2L);
    assertThat(deletedRegistrationPcIds).containsExactly(1L, 2L);
    assertThat(deletedTargetPcIds).containsExactly(1L, 2L);
    assertThat(deletedGroupIds).containsExactly(7L);
  }
}
