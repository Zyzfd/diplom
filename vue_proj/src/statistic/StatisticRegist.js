import 'axios';
import axios from "axios";

export class StatisticRegist{
    computers = [];
    URL = "http://localhost:8079/";
    getComputers(){
        return axios.get(this.URL + "computers")
            .then(response => {
                this.computers = response.data;
            })
            .catch(error => {
                console.log(error);
            });
    }
    async formStat(date1, date2){
        await this.getComputers()
        let dataCount = {};
        for(let computer of this.computers){
            let date = new Date(computer.date);
            if((date >= date1) && (date <= date2)){
                dataCount[date] = (dataCount[date] || 0) + 1;
            }
        }
        console.log(dataCount);
        return dataCount;
    }
}