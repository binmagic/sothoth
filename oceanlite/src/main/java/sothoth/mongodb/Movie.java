package sothoth.mongodb;

import lombok.Data;

import java.util.List;

@Data
public class Movie
{
    private String plot;
    private List<String> genres;
    private String title;
}
