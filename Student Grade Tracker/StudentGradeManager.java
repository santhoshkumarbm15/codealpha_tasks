import java.util.ArrayList;
import java.util.Scanner;

class Student {
    String name;
    double grade;

    Student(String name, double grade) {
        this.name = name;
        this.grade = grade;
    }

    String getStatus() {
        return (grade >= 40) ? "Pass" : "Fail";
    }
}

public class StudentGradeManager {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        ArrayList<Student> students = new ArrayList<>();

        int choice;

        do {
            System.out.println("\n=================================");
            System.out.println(" STUDENT GRADE MANAGEMENT SYSTEM ");
            System.out.println("=================================");
            System.out.println("1. Add Student");
            System.out.println("2. View Report");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");

            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:

                    System.out.print("Enter Student Name: ");
                    String name = sc.nextLine();

                    double grade;

                    while (true) {
                        System.out.print("Enter Grade (0 - 100): ");
                        grade = sc.nextDouble();

                        if (grade >= 0 && grade <= 100) {
                            break;
                        } else {
                            System.out.println("Invalid Grade! Please enter between 0 and 100.");
                        }
                    }

                    sc.nextLine();

                    students.add(new Student(name, grade));

                    System.out.println("Student Added Successfully!");

                    break;

                case 2:

                    if (students.isEmpty()) {
                        System.out.println("No student records found!");
                        break;
                    }

                    double total = 0;
                    double highest = students.get(0).grade;
                    double lowest = students.get(0).grade;

                    System.out.println("\n========== STUDENT REPORT ==========");

                    for (Student s : students) {

                        System.out.println(
                                "Name: " + s.name +
                                " | Grade: " + s.grade +
                                " | Status: " + s.getStatus());

                        total += s.grade;

                        if (s.grade > highest) {
                            highest = s.grade;
                        }

                        if (s.grade < lowest) {
                            lowest = s.grade;
                        }
                    }

                    double average = total / students.size();

                    System.out.println("\n----------- SUMMARY -----------");
                    System.out.println("Total Students : " + students.size());
                    System.out.printf("Average Score  : %.2f%n", average);
                    System.out.println("Highest Score  : " + highest);
                    System.out.println("Lowest Score   : " + lowest);
                    System.out.println("-------------------------------");

                    break;

                case 3:

                    System.out.println("Thank you for using Student Grade Management System!");
                    break;

                default:

                    System.out.println("Invalid Choice! Please try again.");
            }

        } while (choice != 3);

        sc.close();
    }
}