package com.lazydev.program.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.lazydev.pc.model.PC;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "programs")
public class Program {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Getter
    private Long id;

    @Column(nullable = false, length = 64)
    @NotBlank
    @Size(min = 1, max = 64)
    @Getter
    @Setter
    private String name;

    @Column(nullable = false, length = 64)
    @NotBlank
    @Size(min = 4, max = 64)
    @Getter
    @Setter
    private String version;

    @Column(nullable = false, unique = true, length = 64)
    @NotBlank
    @Getter
    @Setter
    private String installSource;

    @NotNull
    @Getter
    @Setter
    @ManyToOne
    @JsonBackReference
    private PC pc;

    public Program(String name, String version, String installSource, PC pc) {
        this.name = name;
        this.version = version;
        this.installSource = installSource;
        this.pc = pc;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Program program = (Program) o;
        return Objects.equals(id, program.id) &&
                Objects.equals(name, program.name) &&
                Objects.equals(version, program.version) &&
                Objects.equals(installSource, program.installSource) &&
                Objects.equals(pc, program.pc);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, version, installSource, pc);
    }
}
